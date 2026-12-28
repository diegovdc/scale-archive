# Repository notes

## Third-party scale repository

`resources/narenratan-scale-library` is a git submodule pointing at
https://github.com/narenratan/scale-library (pinned at commit `e9ccb06`).

Do not use any code from that repository. This includes its Python and npm
packages, scripts, tests, CI configuration, and build files. Only the scale
data in its `scales/` directory may be used.
