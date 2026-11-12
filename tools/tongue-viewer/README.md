# Android完整舌体动画组件

此组件将当前内部Web的观察视图打包为离线HTML，供原生康复页面使用。标准示范与录音都由Android原生播放器负责；HTML只接收元音、轨迹和播放时间。

## 来源与边界

- 取自`yuanyin_backend_Java`的`ai-service/visualization-web/src/lib/{psdDrawing,tpsSolver,trajectory}.ts`，2026-11-11工作树，基线提交`e994cda901b7916add7b1733d666f31569c013bd`。当时Web含用户未提交修改，复用的是用户当前实现，精确字节以清单哈希为准。
- 三份源文件保留当前实现；`mobileViewer.ts`是本次新增的原生页面适配入口，不包含内部标定控件和固定患者对比样例。
- `assets/`包含该系统900像素PSD拆分层、标定JSON和六类正常参考轨迹。APK中的`reference-*.wav`来自同一系统的六类正常参考音，未复制患者录音。
- 当前模板版本为`psd-900-259a2b6e930c7948`，按标定、背景、标准舌层、本次舌层依次拼接计算SHA-256前16位。算法端采用同样顺序。
- 复用的是本项目提供的源码与素材，未引入React或新的Android运行时依赖。esbuild仅为构建工具，不作为APK运行时库。

## 构建

使用Node 22与esbuild 0.28.2：

```powershell
$env:YUANYIN_ESBUILD_PACKAGE='<esbuild包的绝对路径>'
node tools/tongue-viewer/build.mjs
```

产物为`app/src/main/assets/tongue-motion/index.html`及`viewer-manifest.json`。清单记录源文件、素材和最终HTML的SHA-256；输入改变后必须重新构建。六个示范WAV独立打包，构建脚本不生成音频。

`window.TongueViewer.load({vowel,motion?})`载入数据，`seek(milliseconds)`按原生音频时钟定位，`status()`返回加载或绘制错误。参考数据只用于标准示范，录音侧必须来自`data_source=inference`的服务端结果。不存在用固定患者样例填充真实结果的回退路径。

HTML限制网络与外部资源；Android WebView进一步禁止网络访问、文件访问、内容访问和混合内容，不暴露JavaScript原生桥。普通WebView由控制器管理；唯一允许的初始页面地址在WebViewClient中精确拦截，返回APK内的HTML流，不向服务器请求该地址。其他页面导航拒绝。WebView使用明确的填满布局参数、软件绘制与不透明背景，就绪后请求布局和重绘；加载状态通过原生主线程计时并提升到康复页面，在动画容器外显示真实加载、成功说明或错误提示。平板上的实际版本与验证范围见P7.5d核查记录，不由组件配置本身推断兼容性。
