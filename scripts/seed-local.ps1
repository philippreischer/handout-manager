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
    # Deliberately bare: no game system, no description, no nickname, no members.
    @{ UserName = 'Clara'; Email = 'gm.clara@example.com'; Projects = @(
        @{ Name = 'Friday Oneshot'; GameSystem = $null; NickName = $null; Description = $null }
    ) }
)

# Curse of Strahd is chosen so that sorting by display name (Ärni, Chris, Ireena, Van Richten)
# differs from sorting by user name (Ben, Chris, Dana, Emil).
$Players = @(
    @{ UserName = 'Ben'; Email = 'player.ben@example.com'; Joins = @(
        @{ Project = 'Curse of Strahd'; NickName = 'Van Richten' }
        @{ Project = 'Neon Nights'; NickName = 'Ghost' }
    ) }
    @{ UserName = 'Chris'; Email = 'player.chris@example.com'; Joins = @(
        @{ Project = 'Curse of Strahd'; NickName = $null }
    ) }
    @{ UserName = 'Dana'; Email = 'player.dana@example.com'; Joins = @(
        @{ Project = 'Curse of Strahd'; NickName = 'Ireena' }
    ) }
    @{ UserName = 'Emil'; Email = 'player.emil@example.com'; Joins = @(
        @{ Project = 'Curse of Strahd'; NickName = 'Ärni' }
    ) }
    @{ UserName = 'Fiona'; Email = 'player.fiona@example.com'; Joins = @(
        @{ Project = 'Masks of Nyarlathotep'; NickName = $null }
        @{ Project = 'Die Phileasson-Saga'; NickName = 'Tjorne' }
    ) }
    @{ UserName = 'Georg'; Email = 'player.georg@example.com'; Joins = @(
        @{ Project = 'Masks of Nyarlathotep'; NickName = $null }
        @{ Project = 'Die Phileasson-Saga'; NickName = $null }
    ) }
    @{ UserName = 'Hanna'; Email = 'player.hanna@example.com'; Joins = @(
        @{ Project = 'Tomb of Annihilation'; NickName = 'Artus' }
    ) }
    @{ UserName = 'Ivo'; Email = 'player.ivo@example.com'; Joins = @(
        @{ Project = 'Tomb of Annihilation'; NickName = $null }
    ) }
    # Deliberately without a project: for trying the join flow by hand.
    @{ UserName = 'Julia'; Email = 'player.julia@example.com'; Joins = @() }
)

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
foreach ($player in $Players) { Register-Persona -UserName $player.UserName -Email $player.Email }

# Only projects someone joins get a link, so Friday Oneshot shows the "no link" state.
$joinedProjects = $Players | ForEach-Object { $_.Joins } | ForEach-Object { $_.Project } | Sort-Object -Unique
# The token is a credential: kept in memory, never printed.
$inviteTokens = @{}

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

        if ($joinedProjects -contains $project.Name) {
            $link = Invoke-Api -Method Post -Path "/api/projects/$($created.id)/invite-link" `
                -Token $login.accessToken -Body @{}
            $inviteTokens[$project.Name] = $link.token
            Write-Host "      invite link created"
        }
    }
}

Write-Host 'Joining projects via invite links ...'
$joinCount = 0
foreach ($player in $Players) {
    if ($player.Joins.Count -eq 0) { continue }

    $login = Invoke-Api -Method Post -Path '/api/auth/login' -Body @{ email = $player.Email; password = $Password }

    foreach ($join in $player.Joins) {
        if (-not $inviteTokens.ContainsKey($join.Project)) {
            throw "Unknown project '$($join.Project)' for $($player.UserName). Check the spelling in `$Players."
        }

        $joined = Invoke-Api -Method Post -Path "/api/invite-links/$($inviteTokens[$join.Project])/memberships" `
            -Token $login.accessToken -Body @{ nickName = $join.NickName }
        Write-Host "  $($player.UserName) -> [$($joined.id)] $($joined.name)"
        $joinCount++
    }
}

Write-Host ''
Write-Host "Done: $($GameMasters.Count + $Players.Count) personas, $joinCount memberships via invite link, password '$Password'."