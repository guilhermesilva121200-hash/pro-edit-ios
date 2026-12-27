; instalador do Pro Edit: só para a pessoa que instala, sem pedir senha de administrador
[Setup]
AppId={{6E1C2B7A-3D54-4B0E-9A61-50C2F1E7ED17}
AppName=Pro Edit
AppVersion={#VERSAO}
AppVerName=Pro Edit {#VERSAO}
AppPublisher=Guilherme Erhardt
DefaultDirName={localappdata}\Programs\Pro Edit
PrivilegesRequired=lowest
DisableProgramGroupPage=yes
DisableDirPage=yes
DisableReadyPage=yes
OutputDir=sai
OutputBaseFilename=ProEdit-Instalar
SetupIconFile=im\ProEdit\ProEdit.ico
UninstallDisplayIcon={app}\ProEdit.exe
UninstallDisplayName=Pro Edit
Compression=lzma2/max
SolidCompression=yes
WizardStyle=modern
ShowLanguageDialog=no
CloseApplications=force
RestartApplications=no
ArchitecturesAllowed=x64compatible
ArchitecturesInstallIn64BitMode=x64compatible
MinVersion=10.0
ChangesAssociations=yes
[Languages]
Name: "pt"; MessagesFile: "compiler:Languages\BrazilianPortuguese.isl"
[Tasks]
Name: "mesa"; Description: "Criar um atalho na área de trabalho"
[InstallDelete]
Type: filesandordirs; Name: "{app}\base"
Type: filesandordirs; Name: "{app}\runtime"
[Files]
Source: "im\ProEdit\*"; DestDir: "{app}"; Flags: recursesubdirs createallsubdirs ignoreversion
[Icons]
Name: "{autoprograms}\Pro Edit"; Filename: "{app}\ProEdit.exe"
Name: "{autodesktop}\Pro Edit"; Filename: "{app}\ProEdit.exe"; Tasks: mesa
[Registry]
Root: HKCU; Subkey: "Software\Classes\.proedit"; ValueType: string; ValueData: "ProEdit.Projeto"; Flags: uninsdeletekey
Root: HKCU; Subkey: "Software\Classes\ProEdit.Projeto"; ValueType: string; ValueData: "Projeto do Pro Edit"; Flags: uninsdeletekey
Root: HKCU; Subkey: "Software\Classes\ProEdit.Projeto\DefaultIcon"; ValueType: string; ValueData: "{app}\ProEdit.exe,0"
Root: HKCU; Subkey: "Software\Classes\ProEdit.Projeto\shell\open\command"; ValueType: string; ValueData: """{app}\ProEdit.exe"" ""%1"""
[Run]
Filename: "{app}\ProEdit.exe"; Description: "Abrir o Pro Edit"; Flags: nowait postinstall skipifsilent
Filename: "{app}\ProEdit.exe"; Flags: nowait; Check: Reabre
[Code]
function Reabre: Boolean;
begin
  Result := ExpandConstant('{param:REABRE|0}') = '1';
end;
