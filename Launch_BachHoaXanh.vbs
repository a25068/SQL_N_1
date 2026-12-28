Set WshShell = CreateObject("WScript.Shell")
WshShell.CurrentDirectory = CreateObject("Scripting.FileSystemObject").GetParentFolderName(WScript.ScriptFullName)
WshShell.Run """jre\bin\javaw.exe"" -cp ""SQL_N.jar;lib\*"" App", 0, False
