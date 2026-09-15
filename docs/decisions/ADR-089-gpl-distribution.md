# ADR-089 GPL兼容本地APK交付

状态：`VERIFIED`

## 背景

`libyuanyin_audio_core.so`编译Praat 5.0.20的GPL-2.0-or-later衍生源码；
`libyuanyin_audio_jni.so`直接链接该核心，Kotlin应用再通过JNI调用。只随APK提供Native
源码或把两个`.so`视为独立聚合，不能充分覆盖组合程序的GPL义务。

## 决策

- Android组合程序及项目自有代码、JNI胶水和构建脚本按GPL-3.0-or-later交付；第三方
  文件继续保留各自兼容许可证和版权声明。
- 三变体APK都内置GPLv3正文、NOTICE、第三方清单、Praat GPLv2正文、LIBSVM BSD声明、
  Apache-2.0正文以及精确运行时/Native清单。
- 唯一批准的APK交付入口为`packageLocalDelivery`。它只接受干净Git工作树，并把APK、
  同一提交的完整Git源码归档、许可材料和SHA-256清单放入一个交付包。
- `qualityGate`必须拒绝依赖清单漂移、Native来源漏列、许可证正文变化、JNI链接边界变化
  或任一APK缺少许可材料。

## 结果

Praat衍生代码选择GPLv3，Apache-2.0、BSD-3-Clause和LLVM exception组件保持兼容；不再
批准单独交付APK。商店发布、签名覆盖升级和正式渠道仍不在当前范围，本决策不关闭P8的
其他功能、设备、安全或许可外门禁。
