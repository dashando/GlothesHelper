require "xcodeproj"

project = Xcodeproj::Project.new(File.join(__dir__, "iosApp.xcodeproj"))
target = project.new_target(:application, "iosApp", :ios, "16.0")
group = project.main_group.new_group("iosApp", "iosApp")
target.add_file_references([group.new_file("App.swift")])
group.new_file("Info.plist")
target.build_configurations.each do |configuration|
  configuration.build_settings["PRODUCT_BUNDLE_IDENTIFIER"] = "dev.hawk0f.wardrobeai"
  configuration.build_settings["SWIFT_VERSION"] = "5.0"
  configuration.build_settings["INFOPLIST_FILE"] = "iosApp/Info.plist"
  configuration.build_settings["TARGETED_DEVICE_FAMILY"] = "1,2"
  configuration.build_settings["ENABLE_USER_SCRIPT_SANDBOXING"] = "NO"
  configuration.build_settings["GENERATE_INFOPLIST_FILE"] = "NO"
end
project.save
scheme = Xcodeproj::XCScheme.new
scheme.add_build_target(target)
scheme.set_launch_target(target)
scheme.save_as(File.join(__dir__, "iosApp.xcodeproj"), "iosApp", true)
