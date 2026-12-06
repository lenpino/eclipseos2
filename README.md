# Eclipse SDK 2.0.1 for OS/2

EclipseOS2 is a community port of the Eclipse SDK 2.0.1 to 32-bit OS/2 Presentation Manager (x86). The SDK includes the Eclipse workbench, Java Development Tools (JDT), and Plug-in Development Environment (PDE). The port uses native Presentation Manager controls through SWT.

This repository contains the OS/2 launcher, SWT and platform changes, build files, and tests. It is an overlay for building against the original Eclipse 2.0.1 source distribution. For build instructions and porting notes, see the [project documentation](doc/index.html) and the [upstream Eclipse 2.0.1 archive](https://archive.eclipse.org/eclipse/downloads/drops/R-2.0.1-200208291828/).

## Requirements

- An x86 OS/2 installation with Presentation Manager. The port has been tested on ArcaOS and eComStation.
- IBM Java 1.3.1 for OS/2. Use the JRE's `java.exe`. Install the JDK if you also need IBM's Java development tools.
- For the published Eclipse 2.0.1 ZIP, install Base and then Win from the [eCo Software Runtime](https://www.arcanoae.com/resources/downloadables/eco-runtime/) if they are missing. That ZIP uses `ETOOLBAR.DLL` and `PROGRESS.DLL`.
- The IBM VisualAge C++ 4.0 runtime for OS/2. Make `CPPRMI40.DLL` available through `LIBPATH` or `BEGINLIBPATH` from your runtime installation.

Install the runtimes separately. The Eclipse ZIP contains the SDK binaries, resources, and documentation.

## Run from the ZIP

1. Download the `eclipse-sdk-2.0.1-os2-pm-x86-*.zip` asset from [GitHub Releases](https://github.com/lenpino/eclipseos2/releases).
2. Extract it to a writable location, such as `C:\apps`. Keep the directory structure under `eclipse`.
3. Open an OS/2 command prompt in the extracted `eclipse` directory and run:

   ```bat
   C:
   cd \apps\eclipse
   eclipse.exe -vm C:\Java131\jre\bin\java.exe -data C:\work\eclipse201
   ```

Adjust the Java and workspace paths for your machine. Use a new workspace directory outside the installation for the first run. Add `-nosplash` to the command to start without the splash screen. The ZIP also includes `eclipse/README-OS2.txt` for offline reference.

## Rebuild the Java debugger

Run `ant.cmd -Declipsedir.bin=X:/apps/dev/eclipse launching.jar` against an Eclipse 2.0.1 SDK. Install the resulting `-classes-/plugins/org.eclipse.jdt.launching_2.0.1/launching.jar` in the SDK's matching plug-in directory. The patched launcher enables Java debugging and Scrapbook with IBM's OS/2 JDWP transport.

## License

See the [Common Public License 1.0](doc/cpl-v10.html) and the notices shipped with Eclipse.
