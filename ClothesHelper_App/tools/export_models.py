import argparse
import hashlib
import json
import sys
from pathlib import Path

import numpy as np
import onnx
import onnxruntime as ort
import open_clip
import torch
from timm.utils.model import reparameterize_model

ROOT = Path(__file__).resolve().parents[1]
CATEGORIES = {
    "TOP": ["a photo of a t-shirt", "a photo of a shirt", "a photo of a sweater", "a photo of a blouse"],
    "BOTTOM": ["a photo of trousers", "a photo of jeans", "a photo of a skirt", "a photo of shorts"],
    "DRESS": ["a photo of a dress"],
    "OUTERWEAR": ["a photo of a coat", "a photo of a jacket", "a photo of a raincoat"],
    "SHOES": ["a photo of shoes", "a photo of sneakers", "a photo of boots"],
    "ACCESSORY": ["a photo of a hat", "a photo of a scarf", "a photo of a belt", "a photo of a handbag"],
}


class Segmenter(torch.nn.Module):
    def __init__(self, model):
        super().__init__()
        self.model = model

    def forward(self, image):
        return self.model(image)[0]


def export_and_check(model, sample, destination):
    with torch.no_grad():
        reference = model(sample).numpy()
    torch.onnx.export(model, sample, str(destination), input_names=["image"], output_names=["output"], opset_version=17, dynamo=False)
    onnx.checker.check_model(str(destination))
    session = ort.InferenceSession(str(destination), providers=["CPUExecutionProvider"])
    actual = session.run(None, {"image": sample.numpy()})[0]
    maximum_error = float(np.max(np.abs(reference - actual)))
    if not np.allclose(reference, actual, atol=0.0002, rtol=0.002):
        raise RuntimeError(f"ONNX output differs from PyTorch: {destination.name}, {maximum_error}")
    print(json.dumps({"model": destination.name, "shape": list(actual.shape), "maximum_error": maximum_error}))


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--mobileclip", type=Path, default=ROOT / ".venv/mobileclip2_s0.pt")
    parser.add_argument("--u2net-source", type=Path, default=ROOT / ".venv/u2net")
    parser.add_argument("--u2net-weights", type=Path, default=ROOT / ".venv/u2netp.pth")
    args = parser.parse_args()
    torch.set_num_threads(2)
    torch.manual_seed(7)
    output = ROOT / "models"
    output.mkdir(exist_ok=True)
    model, _, preprocess = open_clip.create_model_and_transforms("MobileCLIP2-S0", pretrained=str(args.mobileclip), image_mean=(0, 0, 0), image_std=(1, 1, 1))
    model.eval()
    model = reparameterize_model(model)
    tokenizer = open_clip.get_tokenizer("MobileCLIP2-S0")
    vectors = []
    with torch.no_grad():
        for descriptions in CATEGORIES.values():
            embeddings = model.encode_text(tokenizer(descriptions))
            embeddings = torch.nn.functional.normalize(embeddings, dim=-1)
            vector = torch.nn.functional.normalize(embeddings.mean(dim=0), dim=-1)
            vectors.append(vector.tolist())
    (output / "categories.json").write_text(json.dumps({"categories": list(CATEGORIES), "vectors": vectors}, separators=(",", ":")))
    export_and_check(model.visual, torch.rand(1, 3, 256, 256), output / "mobileclip2_s0.onnx")
    sys.path.insert(0, str(args.u2net_source))
    from model import U2NETP
    segmenter = U2NETP(3, 1)
    segmenter.load_state_dict(torch.load(args.u2net_weights, map_location="cpu", weights_only=True))
    segmenter.eval()
    export_and_check(Segmenter(segmenter), torch.rand(1, 3, 320, 320), output / "u2netp.onnx")
    manifest = {"version": 1, "classification_input": [1, 3, 256, 256], "segmentation_input": [1, 3, 320, 320], "files": {}}
    for file in sorted(output.iterdir()):
        if file.name != "manifest.json":
            manifest["files"][file.name] = {"bytes": file.stat().st_size, "sha256": hashlib.sha256(file.read_bytes()).hexdigest()}
    (output / "manifest.json").write_text(json.dumps(manifest, indent=2))
    print(json.dumps(manifest, indent=2))


if __name__ == "__main__":
    main()
