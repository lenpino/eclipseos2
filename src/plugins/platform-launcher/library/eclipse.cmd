/* Start the Eclipse SDK with its private VisualAge runtime. */
parse source . . launcher .
drive = filespec('D', launcher)
root = drive || filespec('P', launcher)
if directory(strip(root, 'T', '\')) = '' then do
    say 'Could not enter the Eclipse directory:' root
    exit 1
end
if stream(root || 'ECLPMI40.DLL', 'C', 'QUERY EXISTS') = '' then do
    say 'The Eclipse runtime is missing:' root || 'ECLPMI40.DLL'
    exit 1
end

javaHome = strip(value('JAVA_HOME', , 'OS2ENVIRONMENT'), 'B', '"')
if javaHome = '' then javaHome = drive || '\java131'
javaHome = strip(javaHome, 'T', '\')
java = stream(javaHome || '\jre\bin\java.exe', 'C', 'QUERY EXISTS')
if java = '' then java = stream(javaHome || '\bin\java.exe', 'C', 'QUERY EXISTS')
if java = '' then do
    say 'Set JAVA_HOME to the IBM Java 1.3.1 installation directory.'
    exit 1
end

call RxFuncAdd 'SysQueryExtLIBPATH', 'RexxUtil', 'SysQueryExtLIBPATH'
call RxFuncAdd 'SysSetExtLIBPATH', 'RexxUtil', 'SysSetExtLIBPATH'
previousPath = SysQueryExtLIBPATH('B')
privatePath = strip(root, 'T', '\')
if previousPath <> '' then privatePath = privatePath || ';' || previousPath
pathRC = SysSetExtLIBPATH(privatePath, 'B')
if pathRC <> 0 then do
    say 'Could not add the Eclipse directory to BEGINLIBPATH. OS/2 code:' pathRC
    exit pathRC
end

command = '"' || java || '" -cp startup.jar org.eclipse.core.launcher.Main' ,
          '-os os2 -ws pm -arch x86 -nosplash -data "' || root || 'workspace"'
address CMD command '> e213.out 2>&1'
launchRC = rc
if launchRC = 23 then do
    address CMD command '>> e213.out 2>&1'
    launchRC = rc
end
call SysSetExtLIBPATH previousPath, 'B'
exit launchRC
