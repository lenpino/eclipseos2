# EclipseOS2

EclipseOS2 is an evolving port of Eclipse and SWT to 32-bit OS/2 Presentation Manager. It covers the
SWT Java code, its JNI library in C, and the native launcher. Eclipse SDK 2.0.1, a Windows/Java
program, is the current baseline. The project can evolve beyond that version.

## EclipseOS2 VM workflow

- Leo performs inspections, builds, installation changes, and interactive testing on the OS/2 VM. Give him the commands or UI steps and the expected result. Wait for his observations before treating VM behavior as verified.
- The VM has the original Eclipse 2.0.1 sources, including the Windows SWT implementation, under `X:\apps\dev\fuentes\eclipse2.0.1\plugins`. Use those sources as the Windows reference. Ask Leo to provide any files needed locally. Do not search for those sources on the internet.
- Leo tests Eclipse from the existing **Eclipse** desktop icon in the VM. Before handing over a
  build for interactive testing, make that build available from the same icon with its own
  workspace and the startup command documented for that build. Follow `README-VM.md` to update
  the target and confirm the build that opens. Use the icon launch for interactive acceptance.

## Retrieval

- At the start of OS/2 work, load the installed toolkit's `os2-dev` and `know` skills. Use
  `know q '<question in words>'` as the first retrieval step, then check the project's prior findings
  in `doc/lessons.html`, `doc/swt.html`, and `README-VM.md`. Use the toolkit's `os2ref/README.md` to
  locate reference sections for OS/2 API and internals questions.
- Use the library to fill gaps and verify primary sources. Discover books, headers, and other
  material with `os2-lib role <role>`. Use `os2-lib grep` to search the library and open identified
  sources directly when needed. Read only relevant sections or bounded excerpts and reuse earlier
  results. Before treating an empty search as evidence of absence, run `os2-lib check` and check that
  the relevant material was indexed or converted and searched.
- If the hook asks for cache retrieval, query `know` first. For a subsequent direct search, use
  `# know-verify` to check a hit or `# know-miss` to investigate a gap.

## Evidence

Source every technical claim about OS/2, including APIs, constants, types, structures, messages,
ordinals, and behavior. Use index excerpts as pointers and verify claims that support technical
decisions or implementations in the primary sources.

1. Verify signatures, constants, types, and structure layouts against the original IBM Toolkit
   headers from `os2-lib role toolkit-headers headers` and cite `file:line`. Apply this to the
   constants in `OS.java` and the JNI structures in `structs.c`. The local IBM headers are Warp 4
   and lack later APIs such as `DosOpenL`. A symbol can exist even if the local headers omit it.
   The VM builds against its own Toolkit. Ask Leo to check there when a later API may be missing
   locally.
2. Verify semantics and behavior in the official IBM books and cite the book and relevant topic.
3. For eComStation extensions such as `ETOOLBAR.DLL`, `PROGRESS.DLL`, and the splitter, use the
   eComStation documentation and the headers from `os2-lib role ecs-toolkit-headers headers`.
4. Use secondary sources and third-party research only as supporting evidence. Primary sources
   take precedence.
5. Distinguish documentary evidence from observed runtime behavior. State any remaining uncertainty
   and ask Leo to run a focused OS/2 test when sources disagree or behavior needs confirmation.

## Tools and recipes

- `os2-lib` and `know` provide access to the OS/2 library and the knowledge cache.
- `inf2txt.sh` reads IBM `.INF` books as text and needs a one-time `inf2txt-build`.
- `lx_disasm.py`, `lx_export.py`, and `lx_resolve_imports.py` inspect the SWT DLL, the launcher, and
  system DLLs.
- Run `check-rc-ids.py` and `check-mnemonics.py` after every `.rc` edit.
- Keep any host wrappers ahead of the plugin tools on PATH, including the macOS wrappers for
  `os2-lib`, `inf2txt.sh`, and `inf2txt-build`. Call the tools by bare name and preserve PATH order.
  Before a conversion, check which copy will run with `command -v <tool>`.
- Use the toolkit recipes `recipes/porting-a-windows-app.md` for porting,
  `recipes/debugging-an-app.md` for crashes and hangs, and `recipes/inspect-a-binary.md` for binaries.

## Build and test

- Build on OS/2 using VisualAge C++ with `nmake` for native code and Ant 1.5.4 with IBM Java 1.3.1
  for Java code. Keep the Java sources compatible with Java 1.3.
- Main targets are `ant.cmd compile`, `ant.cmd dll`, `ant.cmd swt.jar`, and one target per test
  such as `ant.cmd swt009_13`. `ant.cmd dll` can print `BUILD SUCCESSFUL` when `nmake` failed, so
  ask for the compiler output as well.
- See `README-VM.md` for the VM workflow and known traps. Follow the VM workflow above for build
  and test requests.
- At every Eclipse version upgrade, start with the
  [upgrade procedure](doc/lessons.html#eclipse-version-upgrades). Use it to select files before
  opening source trees, then record the findings for that release in `doc/lessons.html`.

## Line endings

Source files use CRLF and `.gitattributes` disables conversion. Preserve each file's line endings.
`AGENTS.md` and `CLAUDE.md` use LF.

## Findings and contributions

- Record only new, verified, reusable knowledge relevant to OS/2 in the shared local cache using
  `os2-toolkit:know`. Investigate the provenance of conflicting claims before replacing an existing
  entry.
- Keep EclipseOS2 mappings, workarounds, test results, and VM procedures in project documentation
  such as `doc/lessons.html`, `doc/swt.html`, `doc/swtNNN.html`, and `README-VM.md`.
- Any external contribution to the toolkit, including through `os2-toolkit:contribute`, an upstream
  patch, an issue, or a pull request, requires Leo's explicit authorization for that contribution.
  Prepare contributions if asked. Obtain that authorization before sending them.

## Task tracking

This project has no issue tracker and no `.os2track`. Do not look for a tracker or file project
issues on GitHub. Report out-of-scope findings to Leo.

## Git

The public GitHub remote is `origin`. Landing a change means committing to `main` when Leo asks.
Leo pushes. Write commit messages in English with a short imperative subject.
