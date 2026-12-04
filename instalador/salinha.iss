; Instalador da Salinha de Jogo para Windows (Inno Setup 6).
; O GitHub Actions monta este arquivo e publica o SalinhaInstalador.exe em Releases.
; Ele cria o atalho "Salinha de Jogo", que abre o site numa janela própria, sem a barra
; do navegador (Chrome ou Edge), e pode instalar junto o controle virtual.

#ifndef Url
  #define Url "https://cicaamelo13.github.io/salinha-de-jogo/"
#endif
#ifndef Versao
  #define Versao "1.0.0"
#endif

[Setup]
AppId={{8C1F6A52-5A7B-4C1E-9D2E-5A1A7C0B5A11}
AppName=Salinha de Jogo
AppVersion={#Versao}
AppVerName=Salinha de Jogo {#Versao}
AppPublisher=Salinha de Jogo
AppPublisherURL={#Url}
DefaultDirName={localappdata}\Programs\Salinha de Jogo
DefaultGroupName=Salinha de Jogo
DisableProgramGroupPage=yes
DisableDirPage=yes
PrivilegesRequired=lowest
ArchitecturesAllowed=x64compatible
ArchitecturesInstallIn64BitMode=x64compatible
OutputDir=..\dist
OutputBaseFilename=SalinhaInstalador
SetupIconFile=salinha.ico
UninstallDisplayIcon={app}\salinha.ico
UninstallDisplayName=Salinha de Jogo
WizardStyle=modern
Compression=lzma2
SolidCompression=yes
ShowLanguageDialog=no

[Languages]
Name: "pt"; MessagesFile: "compiler:Languages\BrazilianPortuguese.isl"

[Types]
Name: "normal"; Description: "Só a Salinha (pra assistir, conversar e jogar)"
Name: "sala"; Description: "Salinha + controle virtual (computador que transmite o console)"

[Components]
Name: "app"; Description: "Salinha de Jogo"; Types: normal sala; Flags: fixed
Name: "controle"; Description: "Controle virtual (só no computador que transmite o console)"; Types: sala

[Tasks]
Name: "desktop"; Description: "Criar atalhos na área de trabalho"

[Files]
Source: "salinha.ico"; DestDir: "{app}"; Flags: ignoreversion
Source: "..\dist\SalinhaControle.exe"; DestDir: "{app}"; Components: controle; Flags: ignoreversion

[Icons]
Name: "{autoprograms}\Salinha de Jogo"; Filename: "{code:Navegador}"; Parameters: "--app={#Url}?app=1"; IconFilename: "{app}\salinha.ico"
Name: "{autodesktop}\Salinha de Jogo"; Filename: "{code:Navegador}"; Parameters: "--app={#Url}?app=1"; IconFilename: "{app}\salinha.ico"; Tasks: desktop
Name: "{autoprograms}\Salinha - Controle virtual"; Filename: "{app}\SalinhaControle.exe"; Components: controle
Name: "{autodesktop}\Salinha - Controle virtual"; Filename: "{app}\SalinhaControle.exe"; Components: controle; Tasks: desktop

[Run]
Filename: "{code:Navegador}"; Parameters: "--app={#Url}?app=1"; Description: "Abrir a Salinha agora"; Flags: postinstall nowait skipifsilent
Filename: "{app}\SalinhaControle.exe"; Description: "Abrir o controle virtual agora"; Components: controle; Flags: postinstall nowait skipifsilent unchecked

[Code]
{ Usa o Chrome se tiver; se não, o Edge, que já vem no Windows. }
function Achou(Raiz: Integer; Chave: String; var Caminho: String): Boolean;
begin
  Result := RegQueryStringValue(Raiz, Chave, '', Caminho) and FileExists(Caminho);
end;

function Navegador(Param: String): String;
var
  P: String;
  Lista: TArrayOfString;
  I: Integer;
begin
  if Achou(HKCU, 'SOFTWARE\Microsoft\Windows\CurrentVersion\App Paths\chrome.exe', P) or
     Achou(HKLM64, 'SOFTWARE\Microsoft\Windows\CurrentVersion\App Paths\chrome.exe', P) or
     Achou(HKLM32, 'SOFTWARE\Microsoft\Windows\CurrentVersion\App Paths\chrome.exe', P) then
  begin
    Result := P;
    exit;
  end;
  SetArrayLength(Lista, 5);
  Lista[0] := ExpandConstant('{commonpf64}\Google\Chrome\Application\chrome.exe');
  Lista[1] := ExpandConstant('{commonpf32}\Google\Chrome\Application\chrome.exe');
  Lista[2] := ExpandConstant('{localappdata}\Google\Chrome\Application\chrome.exe');
  Lista[3] := ExpandConstant('{commonpf32}\Microsoft\Edge\Application\msedge.exe');
  Lista[4] := ExpandConstant('{commonpf64}\Microsoft\Edge\Application\msedge.exe');
  for I := 0 to 4 do
    if FileExists(Lista[I]) then
    begin
      Result := Lista[I];
      exit;
    end;
  if Achou(HKLM64, 'SOFTWARE\Microsoft\Windows\CurrentVersion\App Paths\msedge.exe', P) or
     Achou(HKLM32, 'SOFTWARE\Microsoft\Windows\CurrentVersion\App Paths\msedge.exe', P) then
    Result := P
  else
    Result := Lista[3];
end;
