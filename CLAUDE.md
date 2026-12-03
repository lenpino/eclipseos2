# EclipseOS2

@AGENTS.md

EclipseOS2 is an evolving port of Eclipse and SWT to 32-bit OS/2 Presentation Manager: the SWT
Java code, its JNI library in C, and the native launcher. The baseline is Eclipse SDK 2.0.1, a
Windows/Java program; that version is the current starting point, not a limit on the project.

## Evidence

The model's internal knowledge is not sufficient technical evidence for any OS/2 fact: an API, a
constant, a structure, a message, an ordinal or a behaviour. Every such fact needs a source.

Verification order, highest first:

1. **Original headers** for signatures, constants, types and structures: the IBM Toolkit headers
   (`os2-lib role toolkit-headers headers`). Cite `file:line`. This applies to the constants in
   `OS.java` and the structures in `structs.c` too.
2. **Official IBM documentation** for semantics and behaviour: the IBM books in the OS/2 library.
3. **eComStation documentation** for its extensions: the eComStation controls (`ETOOLBAR.DLL`,
   `PROGRESS.DLL`, splitter) are in `os2-lib role ecs-toolkit-headers headers`, not in IBM's
   headers.
4. **Secondary sources and third-party research** as supporting evidence only. They never override
   levels 1-3 on their own.
5. **Tests on real OS/2** to settle uncertainty, and contradictions between sources. Leo runs them
   (see `AGENTS.md`).

The IBM headers are the **Warp 4** edition. They lack later APIs such as `DosOpenL`, so a symbol
missing from them is not proof that it does not exist. The VM builds against its own toolkit; ask
Leo to check there.

Windows behaviour comes from the original Eclipse 2.0.1 sources described in `AGENTS.md`.

## Retrieval

- At the start of any OS/2 task load the `os2-toolkit:os2-dev` skill (the os2-toolkit plugin), and
  route OS/2 API/internals questions through its `os2ref/README.md` router.
- Use the knowledge cache (`os2-toolkit:know`) as the first retrieval step, then this project's own
  findings in `doc/lessons.html`, `doc/swt.html` and `README-VM.md`. Go to the library only for what
  those do not answer.
- Do not repeat a search that has already answered the question, and do not load whole books,
  headers or documents. Retrieve only the relevant sections: `os2-lib grep`, `know q`, or a
  bounded read around the hit.
- Find books, headers and other material with `os2-lib role <role>` and search them with
  `os2-lib grep`, never by a path. Run `os2-lib check` before trusting an empty search: a book
  listed there as unconverted was not searched.

## Tools

The plugin puts these on PATH:

- `os2-lib`, `know` - the OS/2 library and the knowledge cache
- `inf2txt.sh` - read IBM `.INF` books as text (needs `inf2txt-build` once)
- `lx_disasm.py`, `lx_export.py`, `lx_resolve_imports.py` - inspect the SWT DLL, the launcher and
  system DLLs
- `check-rc-ids.py`, `check-mnemonics.py` - run after every `.rc` edit

The host platform may provide its own wrappers for some of these tools (for example, BSD-safe
versions of `os2-lib`, `inf2txt.sh` and `inf2txt-build` on macOS). Those wrappers come before the
plugin's copies on PATH and must keep that precedence: call tools by bare name, never by the
plugin's path, and do not reorder PATH. Before a conversion, `command -v <tool>` shows which copy
will run.

## Build and test

- Toolchain: VisualAge C++ with `nmake` for the native code, Ant 1.5.4 and IBM Java 1.3.1 for the Java
  code. All of it runs on OS/2; nothing is built on the host machine. Java sources must stay within
  what Java 1.3 accepts.
- Main targets: `ant.cmd compile`, `ant.cmd dll`, `ant.cmd swt.jar`, and one target per test
  (`ant.cmd swt009_13`). `ant.cmd dll` can print `BUILD SUCCESSFUL` when `nmake` failed, so ask for the
  compiler output as well.
- `README-VM.md` has the VM workflow and its known traps. Leo runs the VM steps (see `AGENTS.md`).
- Toolkit recipes: `recipes/porting-a-windows-app.md` for porting work,
  `recipes/debugging-an-app.md` for crashes and hangs, `recipes/inspect-a-binary.md` for binaries.
- Sources are CRLF and `.gitattributes` disables conversion. Keep each file's line endings.
  `CLAUDE.md` and `AGENTS.md` are LF.

## Findings

Keep two kinds of knowledge apart:

- **General OS/2 knowledge** - true of OS/2 regardless of this project (an API's behaviour, a
  header quirk, a toolchain trap). It may be recorded in the local knowledge cache with
  `os2-toolkit:know`.
- **EclipseOS2-specific knowledge** - how this port maps SWT onto PM, its workarounds, test results,
  VM procedures. It stays in the project documentation: `doc/lessons.html`, `doc/swt.html`,
  `doc/swtNNN.html`, `README-VM.md`. It does not go into the toolkit.

## Cards

This project has no issue tracker and no `.os2track`. Do not look for one or file issues on GitHub.
Report out-of-scope findings to Leo.

## Code and landing

Git, with a public GitHub remote (`origin`). Landing a change means a commit on `main`, made when Leo
asks for it. Leo pushes. Commit messages are in English, with a short imperative subject.

## Contributing

Any external contribution to the toolkit - through `os2-toolkit:contribute`, an upstream patch, an
issue or a pull request - requires Leo's explicit authorization for that contribution. Prepare it
if asked, but do not send it without that authorization.
