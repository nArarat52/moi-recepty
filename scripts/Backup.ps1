param([string]$Destination)
$ErrorActionPreference='Stop'
$projectRoot=Split-Path -Parent $PSScriptRoot
if(-not $Destination){$Destination=Join-Path $projectRoot ('backups\recipes-'+(Get-Date -Format 'yyyyMMdd-HHmmss')+'.zip')}
$Destination=[IO.Path]::GetFullPath($Destination)
if([IO.Path]::GetExtension($Destination) -ne '.zip'){throw 'Укажите файл .zip для копии БД и фотографий.'}
if(Test-Path -LiteralPath $Destination){throw 'Файл копии уже существует. Выберите другой путь.'}
New-Item -ItemType Directory -Path (Split-Path -Parent $Destination) -Force | Out-Null
. (Join-Path $PSScriptRoot 'BackupStage.ps1')
$stage=New-RecipeBackupStage
$remote="/tmp/$([IO.Path]::GetFileName($stage)).dump"
$restartApi=$false
Push-Location $projectRoot
try {
    $restartApi=[bool](Invoke-RecipeCompose ps --status running -q api)
    Invoke-RecipeCompose stop api
    Invoke-RecipeCompose exec -T db pg_dump -U recipes -d recipes -Fc -f $remote
    $dump=Join-Path $stage 'database.dump'
    Invoke-RecipeCompose cp "db:$remote" $dump
    Invoke-RecipeCompose run --rm --no-deps -T --volume "$($stage):/bundle" api python -m app.photo_backup export
    $sha=(Get-FileHash -LiteralPath $dump -Algorithm SHA256).Hash
    Set-Content -LiteralPath (Join-Path $stage 'database.sha256') -Value $sha -Encoding ascii
    Compress-Archive -Path (Join-Path $stage '*') -DestinationPath $Destination
    Write-Host "Резервная копия БД и фотографий: $Destination"
    Get-FileHash -LiteralPath $Destination -Algorithm SHA256
} finally {
    try {
        docker compose exec -T db rm -f $remote
        if($restartApi){Invoke-RecipeCompose start api}
    } finally {
        Pop-Location
        Remove-RecipeBackupStage
    }
}
