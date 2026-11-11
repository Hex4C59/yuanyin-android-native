# Third-Party Notices

This inventory covers code linked into the Android application and the Native
audio implementation. Exact resolved JVM/Android coordinates are locked in
`licenses/runtime-components.txt`; exact Native source paths are locked in
`licenses/native-components.json`.

## Praat 5.0.20

- Authors and copyright holders include Paul Boersma and David Weenink; original
  notices remain in the imported files where present.
- Upstream: `https://github.com/praat/praat`, tag `v5.0.20`, commit
  `703047929069289afd2d60277e65222231881bb5`.
- Local sources were transformed by Chunming Wei for the historical
  `libdetecttone` implementation and have subsequent Yuanyin integration changes.
- License: `GPL-2.0-or-later`; the exact upstream GPLv2 text is retained as
  `licenses/GPL-2.0-Praat.txt`.

The Kotlin application calls the modified core through JNI, and
`libyuanyin_audio_jni.so` directly links `libyuanyin_audio_core.so`. The
distribution therefore treats the Android application as a combined work and
uses GPL-3.0-or-later for the combined program.

## LIBSVM 3.0

- Copyright (c) 2000-2010 Chih-Chung Chang and Chih-Jen Lin.
- Upstream: `https://github.com/cjlin1/libsvm`, tag `v300`, commit
  `90c47ca2061a5bde753990ddfbf1ae312e22d90e`.
- License: BSD-3-Clause; the required notice is retained as
  `licenses/BSD-3-Clause-LIBSVM.txt`.
- The local prediction and scaling sources contain historical modifications.

## Android And JVM Runtime Components

The resolved component inventory contains these reviewed families:

- AndroidX and Google Accompanist: Apache-2.0.
- Kotlin, KotlinX, JetBrains Compose, and JetBrains annotations: Apache-2.0.
- Coil: Apache-2.0.
- OkHttp, Okio, and Retrofit: Apache-2.0.
- Guava, JSpecify, and ListenableFuture compatibility artifacts: Apache-2.0.

The Apache License 2.0 text is retained as `licenses/Apache-2.0.txt`. These
licenses are compatible with the selected GPLv3 terms. Build and test tooling
that does not enter the APK is outside the runtime inventory.

## Android NDK And LLVM Runtime

The Native libraries are built with Android NDK r28.2.13676358. LLVM runtime
code incorporated by the toolchain is available under Apache-2.0 WITH
LLVM-exception. Android system libraries are not shipped as project source.

## Project-Provided Content

Images, audio, video, city data, tone model data, and other product content were
provided through the approved current Widget or its audited migration inputs.
They are not third-party code dependencies. Under the explicit project delivery
direction, they accompany the GPL-3.0-or-later application and are included byte
for byte in the corresponding source archive.

## Distribution Compatibility Result

The bundled tongue-motion viewer reuses project-provided TypeScript rendering
code, PSD layers, calibration, and six normal-reference audio/trajectory assets
from the Yuanyin backend visualization project. Exact snapshot hashes and
provenance are recorded in `tools/tongue-viewer/README.md` and the packaged
`tongue-motion/viewer-manifest.json`. The bundle has no React or other additional
JavaScript runtime package; esbuild is build tooling only.

The selected GPL-3.0-or-later distribution route is compatible with the
GPL-2.0-or-later Praat derivatives, BSD-3-Clause LIBSVM sources, Apache-2.0
runtime components, and the LLVM exception. The supported local delivery is a
single bundle containing the APK, exact-commit source archive, license texts,
notices, and checksums. Delivering a standalone APK, omitting the matching source,
or introducing an unreviewed runtime or Native component is prohibited by the
automated distribution gate.
