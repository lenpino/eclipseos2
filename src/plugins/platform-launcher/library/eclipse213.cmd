/* REXX: Start the Eclipse 2.1.3 Workbench in its own workspace. */
parse source . . launcher .
drive = filespec('D', launcher)
root = strip(drive || filespec('P', launcher), 'T', '\')
if directory(root) = '' then do
    say 'Could not enter the Eclipse directory:' root
    exit 1
end

javaHome = value('JAVA_HOME', , 'OS2ENVIRONMENT')
if javaHome = '' then javaHome = drive'\java131'
java = javaHome'\jre\bin\java.exe'
if stream(java, 'C', 'QUERY EXISTS') = '' then do
    say 'IBM Java launcher not found at' java
    exit 1
end

command = '"'java'" -cp startup.jar org.eclipse.core.launcher.Main' ,
          '-os os2 -ws pm -arch x86 -nosplash -data "'root'\workspace"'
/* Eclipse asks the launcher to restart once after updating the workspace. */
address CMD command '> e213.out 2>&1'
result = rc
if result = 23 then do
    address CMD command '>> e213.out 2>&1'
    result = rc
end
exit result
