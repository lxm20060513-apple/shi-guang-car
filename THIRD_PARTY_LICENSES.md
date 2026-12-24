# Third-Party License References / 第三方许可引用

Timbre is distributed under the repository-root [GPL-3.0 license](LICENSE).
This document records selected source imports and adaptations, rather than an
exhaustive inventory of Gradle dependencies, submodules, fonts, or other assets.
Those components retain their own copyright and license notices.

Timbre 按根目录的 [GPL-3.0 许可证](LICENSE) 发布。本文记录部分直接引入或
改编的源码，不是 Gradle 依赖、子模块、字体和其他素材的完整清单；这些组件
继续遵循各自的版权和许可证声明。

| Project | Contribution/reference | License |
| --- | --- | --- |
| [quickjs-wrapper (wang.harlon.quickjs:wrapper-android 3.2.3)](https://github.com/HarlonWang/quickjs-wrapper) | QuickJS Android/JVM runtime used by the LX custom-source host (`modules/platform/.../lxsource/`) | Apache-2.0 |
| [FFmpeg 6.0](https://ffmpeg.org/) | Minimal static build (APE/WMA/DSD/AIFF decoders and demuxers) inside `libextaudio.so`; build source and GPG-verified provenance in [`tools_pub/extaudio/`](tools_pub/extaudio/) | LGPL-2.1-or-later, as declared by the configured FFmpeg build |

File-specific notices remain authoritative. Timbre's native alternative
license covers only the owned portions listed in the
[native license document](modules/native/src/main/cpp/README.md); it does not
replace any third-party license.

Timbre 的 Native 替代授权仅覆盖 [Native 授权说明](modules/native/src/main/cpp/README.md)
中列出的自有部分，不替代第三方许可证。
