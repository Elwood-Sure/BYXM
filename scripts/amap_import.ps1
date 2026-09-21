# ============================================================
# AMap coordinate bulk import script (PowerShell)
# Fill animal.lng/lat from shelter_location via AMap geocoding API.
# Depends on: curl.exe (built-in), mysql CLI (MySQL Server 8.4)
#
# Usage:
#   # preview only (no DB write)
#   powershell -ExecutionPolicy Bypass -File scripts\amap_import.ps1 -Key <KEY> -DryRun
#   # run actual import
#   powershell -ExecutionPolicy Bypass -File scripts\amap_import.ps1 -Key <KEY>
# Notes:
#   - same address geocoded once (hashtable cache), 1s sleep for QPS limit
#   - addresses without result are skipped and logged
# ============================================================

param(
    [Parameter(Mandatory = $true)][string]$Key,
    [switch]$DryRun
)

# Force UTF-8 so that utf8mb4 bytes from mysql.exe are decoded correctly on PS 5.1
try { chcp 65001 | Out-Null } catch {}
$OutputEncoding = New-Object System.Text.UTF8Encoding($false)
[Console]::OutputEncoding = New-Object System.Text.UTF8Encoding($false)

$ErrorActionPreference = 'Continue'
$MYSQL = 'C:\Program Files\MySQL\MySQL Server 8.4\bin\mysql.exe'
$GEO = 'https://restapi.amap.com/v3/geocode/geo'
$DB = 'stray_animal'
$CONN = @('-uroot','-proot123456','--host=127.0.0.1','--port=3306',"--database=$DB",'--default-character-set=utf8mb4')

function Invoke-Mysql([string]$sql) {
    $out = & $MYSQL @CONN -N -e $sql 2>$null
    if ($LASTEXITCODE -ne 0) { throw "mysql query failed: $sql" }
    return $out
}

function Get-Geocode([string]$address, [string]$key) {
    $url = "$GEO?key=$key&address=" + [uri]::EscapeDataString($address)
    try {
        $json = curl.exe -s $url
        $obj = $json | ConvertFrom-Json
        if ($obj.status -ne '1') { Write-Host "  [api-fail] $address : $($obj.info)" -ForegroundColor Yellow; return $null }
        if (-not $obj.geocodes -or -not $obj.geocodes[0].location) { Write-Host "  [no-result] $address" -ForegroundColor Yellow; return $null }
        return $obj.geocodes[0].location
    } catch {
        Write-Host "  [request-err] $address : $_" -ForegroundColor Yellow
        return $null
    }
}

# 1. fetch records with null coords
$rows = @(Invoke-Mysql "SELECT id, shelter_location FROM animal WHERE is_deleted=0 AND (lng IS NULL OR lat IS NULL) AND shelter_location IS NOT NULL AND TRIM(shelter_location) <> '' ORDER BY id;")
if ($rows.Count -eq 0) {
    Write-Host 'No records need coordinates (all filled or no address).'
    return
}
Write-Host "Pending: $($rows.Count) rows"

# 2. geocode with dedup + rate limit
$cache = @{}
$updates = @()
$i = 0
foreach ($line in $rows) {
    $i++
    $parts = $line -split "`t", 2
    $rid = [int]$parts[0]
    $addr = $parts[1]
    if (-not $cache.ContainsKey($addr)) {
        $cache[$addr] = Get-Geocode $addr $Key
        Start-Sleep -Seconds 1
    }
    $loc = $cache[$addr]
    if ($loc) {
        $xy = $loc -split ','
        $updates += [pscustomobject]@{ id = $rid; lng = $xy[0]; lat = $xy[1] }
        Write-Host "  [$i/$($rows.Count)] id=$rid $addr -> $loc"
    } else {
        Write-Host "  [$i/$($rows.Count)] id=$rid $addr -> skipped"
    }
}

if ($DryRun) {
    Write-Host "`n[dry-run] would update $($updates.Count) rows. DB untouched."
    return
}

# 3. write + run UPDATE sql
$tmp = Join-Path $PSScriptRoot '_import_updates.sql'
"SET NAMES utf8mb4;" | Set-Content $tmp -Encoding UTF8
foreach ($u in $updates) {
    "UPDATE animal SET lng=$($u.lng), lat=$($u.lat) WHERE id=$($u.id) AND is_deleted=0;" | Add-Content $tmp -Encoding UTF8
}
try {
    & $MYSQL @CONN -e "source $tmp" 2>$null
} finally {
    Remove-Item $tmp -ErrorAction SilentlyContinue
}
Write-Host "`nImport done: updated $($updates.Count), skipped $(($rows.Count) - $updates.Count)."
