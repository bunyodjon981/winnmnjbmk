#define MyAppName "Do'st Arena"
#define MyAppVersion "1.0.0"
#define MyAppPublisher "Do'st Arena"
#define MyAppExeName "DostArena.exe"

[Setup]
AppId={{8F93A4D2-3E5B-4B71-9E20-4C6F8A19D402}
AppName={#MyAppName}
AppVersion={#MyAppVersion}
AppPublisher={#MyAppPublisher}
DefaultDirName={autopf}\Dost Arena
DefaultGroupName={#MyAppName}
AllowNoIcons=yes
OutputDir=build\installer
OutputBaseFilename=DostArena-Win7-32bit-Setup
SetupIconFile=DostArena.ico
UninstallDisplayIcon={app}\{#MyAppExeName}
Compression=lzma2
SolidCompression=yes
WizardStyle=modern
; Compatible with Windows 7 SP1 32-bit (x86) and 64-bit (x64)
MinVersion=6.1sp1
ArchitecturesAllowed=x86 x64
PrivilegesRequired=admin

[Languages]
Name: "english"; MessagesFile: "compiler:Default.isl"

[Tasks]
Name: "desktopicon"; Description: "{cm:CreateDesktopIcon}"; GroupDescription: "{cm:AdditionalIcons}"

[Files]
Source: "build\package\{#MyAppExeName}"; DestDir: "{app}"; Flags: ignoreversion
Source: "DostArena.ico"; DestDir: "{app}"; Flags: ignoreversion
Source: "build\package\jre\*"; DestDir: "{app}\jre"; Flags: ignoreversion recursesubdirs createallsubdirs

[Icons]
Name: "{group}\{#MyAppName}"; Filename: "{app}\{#MyAppExeName}"; IconFilename: "{app}\DostArena.ico"
Name: "{group}\O'chirish ({#MyAppName})"; Filename: "{uninstallexe}"
Name: "{autodesktop}\{#MyAppName}"; Filename: "{app}\{#MyAppExeName}"; IconFilename: "{app}\DostArena.ico"; Tasks: desktopicon

[Run]
; Allow TCP port 45678 through Windows Firewall for Phone <-> PC local Wi-Fi/Hotspot multiplayer
Filename: "{sys}\netsh.exe"; Parameters: "advfirewall firewall add rule name=""Dost Arena TCP 45678"" dir=in action=allow protocol=TCP localport=45678"; Flags: runhidden; StatusMsg: "Wi-Fi tarmoq ruxsati sozlanmoqda..."
Filename: "{app}\{#MyAppExeName}"; Description: "{cm:LaunchProgram,{#StringChange(MyAppName, '&', '&&')}}"; Flags: nowait postinstall skipifsilent

[UninstallRun]
Filename: "{sys}\netsh.exe"; Parameters: "advfirewall firewall delete rule name=""Dost Arena TCP 45678"""; Flags: runhidden; RunOnceId: "RemoveFirewallRule"
