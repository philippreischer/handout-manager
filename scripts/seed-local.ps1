# Local development only: wipes the local database and fills it with test personas.
# Never point this script at a real environment.
#
# Must be saved as UTF-8 with BOM. Windows PowerShell 5.1 reads BOM-less files as
# Windows-1252, which turns every umlaut in the persona data into two broken characters.

$ErrorActionPreference = 'Stop'

$BaseUrl   = 'http://localhost:8080'
$Container = 'handout_manager_db'
$DbUser    = 'handout_manager'
$DbName    = 'handout_manager'
$Password  = 'pass1234'

$GameMasters = @(
    @{ UserName = 'Anna'; Email = 'gm.anna@example.com'; Projects = @(
        @{ Name = 'Curse of Strahd'; GameSystem = 'D&D 5e'; NickName = 'Madam Eva'
           Description = "The mists close in around the village of Barovia.`n`nSession zero: bring your character backstories." }
        @{ Name = 'Masks of Nyarlathotep'; GameSystem = 'Call of Cthulhu 7e'; NickName = $null
           Description = 'A globe-spanning investigation, starting in New York, 1925.' }
        @{ Name = 'Neon Nights'; GameSystem = 'Shadowrun 6e'; NickName = 'Mr. Johnson'
           Description = $null }
    ) }
    @{ UserName = 'Bernd'; Email = 'gm.bernd@example.com'; Projects = @(
        @{ Name = 'Tomb of Annihilation'; GameSystem = 'D&D 5e'; NickName = $null
           Description = 'A death curse grips the world. The answer lies somewhere in Chult.' }
        @{ Name = 'Die Phileasson-Saga'; GameSystem = 'Das Schwarze Auge 5'; NickName = 'Der Erzähler'
           Description = 'Zwölf Aufgaben, zwei Drachenschiffe und eine Wettfahrt um die ganze Welt.' }
    ) }
    # Deliberately bare: no game system, no description, no nickname.
    @{ UserName = 'Clara'; Email = 'gm.clara@example.com'; Projects = @(
        @{ Name = 'Friday Oneshot'; GameSystem = $null; NickName = $null; Description = $null }
    ) }
)

$Players = @('Ben', 'Chris', 'Dana', 'Emil', 'Fiona', 'Georg', 'Hanna', 'Ivo', 'Julia')

# Windows PowerShell 5.1 does not reliably send a string body as UTF-8, so the body is
# converted to UTF-8 bytes here. This only covers the request: the script file itself
# must still be saved with BOM (see the top of this file).
function Invoke-Api {
    param([string]$Method, [string]$Path, [hashtable]$Body, [string]$Token)

    $headers = @{}
    if ($Token) { $headers['Authorization'] = "Bearer $Token" }
    $bytes = [System.Text.Encoding]::UTF8.GetBytes(($Body | ConvertTo-Json))

    Invoke-RestMethod -Method $Method -Uri "$BaseUrl$Path" -Headers $headers `
        -ContentType 'application/json; charset=utf-8' -Body $bytes
}

function Register-Persona {
    param([string]$UserName, [string]$Email)

    Invoke-Api -Method Post -Path '/api/auth/register' `
        -Body @{ email = $Email; password = $Password; userName = $UserName } | Out-Null
    Write-Host "  registered $Email"
}

# Checked before wiping, so a stopped backend never leaves an empty database behind.
$port = ([uri]$BaseUrl).Port
if (-not (Test-NetConnection -ComputerName localhost -Port $port -InformationLevel Quiet -WarningAction SilentlyContinue)) {
    throw "Backend is not reachable at $BaseUrl. Start it first."
}

Write-Host 'Wiping the local database ...'
docker exec $Container psql -U $DbUser -d $DbName -v ON_ERROR_STOP=1 `
    -c 'TRUNCATE user_account, project RESTART IDENTITY CASCADE;' | Out-Null
# docker is a native program: $ErrorActionPreference does not see its exit code.
if ($LASTEXITCODE -ne 0) { throw "TRUNCATE failed. Is the container '$Container' running?" }

Write-Host 'Registering personas ...'
foreach ($gameMaster in $GameMasters) { Register-Persona -UserName $gameMaster.UserName -Email $gameMaster.Email }
foreach ($player in $Players) { Register-Persona -UserName $player -Email "player.$($player.ToLower())@example.com" }

Write-Host 'Creating projects ...'
foreach ($gameMaster in $GameMasters) {
    $login = Invoke-Api -Method Post -Path '/api/auth/login' -Body @{ email = $gameMaster.Email; password = $Password }

    foreach ($project in $gameMaster.Projects) {
        $created = Invoke-Api -Method Post -Path '/api/projects' -Token $login.accessToken -Body @{
            name        = $project.Name
            gameSystem  = $project.GameSystem
            description = $project.Description
            nickName    = $project.NickName
        }
        Write-Host "  [$($created.id)] $($created.name) -> $($gameMaster.Email)"
    }
}

Write-Host ''
Write-Host "Done: $($GameMasters.Count + $Players.Count) personas, password '$Password'."