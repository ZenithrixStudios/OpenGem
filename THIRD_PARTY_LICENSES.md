# Third-party licenses

OpenGem is licensed under the GNU General Public License, version 3 or later
(see `LICENSE`). This file collects the notices and license texts of the
third-party components OpenGem uses, and of the MIT-licensed reference projects
whose logic GemRoute may adapt.

Modified by Zenithrix Studios — December 2026

## Runtime and build dependencies

| Component | License | Notice |
| --- | --- | --- |
| AndroidX / Jetpack Compose / Material Components / Material Icons | Apache License 2.0 | Copyright (C) The Android Open Source Project |
| Kotlin, Kotlin Coroutines, kotlinx.serialization | Apache License 2.0 | Copyright (C) JetBrains s.r.o. and contributors |
| Termux, Termux:API, Termux:X11 | GNU GPL v3.0 | Copyright (C) Termux contributors; see the component sources and the files shipped with them |
| PRoot | GNU GPL v2.0 | Copyright (C) PRoot contributors |
| Eruda | MIT License | Copyright (C) Eruda contributors (`app/src/main/assets/eruda/LICENSE`) |
| agy_ide_bridge and bundled Go modules | as declared by each module | see `agy_ide_bridge/go.mod` and the module sources |

The full license texts of the Apache-2.0 and GPL components are available from
their upstream projects and are preserved in the source tree where they ship.

## MIT reference projects for GemRoute

GemRoute is implemented clean-room in Kotlin. The following MIT-licensed
projects are vendored in the repository as reference material
(`VansRouter-0.92.4/` and `freellmapi-0.16.72/`). If any of their logic is
ported or adapted into GemRoute, the copyright notices and the MIT license
texts below apply to the adapted portions, and the adapted files will name the
source project.

### VansRouter

MIT License

Copyright (c) 2024-2026 decolua and contributors

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.

### freellmapi

MIT License

Copyright (c) 2026 Tashfeen Ahmed

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
