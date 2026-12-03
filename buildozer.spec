
[app]

title = Style AI
package.name = styleai
package.domain = org.styleai

source.dir = .
source.include_exts = py,ttf,png,jpg,jpeg,webp,json

version = 1.0.0

requirements = python3,kivy,plyer,arabic-reshaper,python-bidi
p4a.branch = issue_fix
orientation = portrait
fullscreen = 0

android.permissions = INTERNET,READ_MEDIA_IMAGES,READ_EXTERNAL_STORAGE

android.api = 35
android.minapi = 24
android.archs = arm64-v8a

[buildozer]

log_level = 2
warn_on_root = 1
