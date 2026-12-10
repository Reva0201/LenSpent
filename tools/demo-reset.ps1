# Demo reset for LensSpent.
#
# Produces the state the demo is presented from: a clean install of the release APK, onboarded
# offline (no account), with a monthly budget and a believable ledger.
#
# Every step drives the real UI, so the result is exactly what a person tapping would have made.
# Nothing here touches Supabase: a build that never signs in cannot pull old rows back.
#
# Usage, from the repository root, with the emulator running:
#   powershell -ExecutionPolicy Bypass -File tools/demo-reset.ps1
#
# Optional:
#   -ApkPath <path>   install a different artifact (defaults to the rc7 release build)
#   -KeepInstall      skip the uninstall/install and only re-seed an already clean install

param(
    [string]$ApkPath = 'app\build\outputs\apk\release\LensSpent-1.0-rc7.apk',
    [switch]$KeepInstall
)

$ErrorActionPreference = 'Stop'
$adb = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
$pkg = 'org.umn.lensspent'
$xmlPath = "$env:TEMP\lensspent-ui.xml"

if (-not (Test-Path $adb)) { throw "adb not found at $adb" }

function Get-Ui {
    & $adb shell uiautomator dump /sdcard/ui.xml 2>&1 | Out-Null
    & $adb shell cat /sdcard/ui.xml > $xmlPath
    & $adb shell rm /sdcard/ui.xml
    return [xml](Get-Content $xmlPath)
}

function Get-Center([string]$bounds) {
    if ($bounds -notmatch '\[(-?\d+),(-?\d+)\]\[(-?\d+),(-?\d+)\]') { throw "bad bounds: $bounds" }
    return @((([int]$Matches[1] + [int]$Matches[3]) / 2), (([int]$Matches[2] + [int]$Matches[4]) / 2))
}

function Tap-Node($node) {
    $c = Get-Center $node.bounds
    & $adb shell input tap $c[0] $c[1]
}

function Find-Text([string]$text) {
    $ui = Get-Ui
    return $ui.SelectNodes('//node') | Where-Object { $_.text -eq $text } | Select-Object -First 1
}

function Tap-Text([string]$text, [int]$timeoutMs = 4000) {
    $deadline = (Get-Date).AddMilliseconds($timeoutMs)
    while ((Get-Date) -lt $deadline) {
        $node = Find-Text $text
        if ($node) { Tap-Node $node; return }
        Start-Sleep -Milliseconds 250
    }
    throw "text not found: $text"
}

function Tap-Desc([string]$desc) {
    $ui = Get-Ui
    $node = $ui.SelectNodes('//node') | Where-Object { $_.'content-desc' -eq $desc } | Select-Object -First 1
    if (-not $node) { throw "desc not found: $desc" }
    # The icon carries the description; its clickable parent owns the hit area.
    $parent = $node.ParentNode
    if ($parent -and $parent.clickable -eq 'true') { Tap-Node $parent } else { Tap-Node $node }
}

function Reset-App {
    Write-Host 'uninstalling and installing'
    & $adb uninstall $pkg 2>&1 | Out-Null
    & $adb install -r $ApkPath 2>&1 | Select-Object -Last 1
    & $adb shell am start -n "$pkg/$pkg.MainActivity" 2>&1 | Out-Null
    Start-Sleep -Seconds 8
}

function Complete-Onboarding([string]$name, [int]$budget) {
    Write-Host 'onboarding (offline: no account)'
    Tap-Text 'Get started'
    Start-Sleep -Seconds 2
    Tap-Text 'Set up later'
    Start-Sleep -Seconds 2

    $ui = Get-Ui
    $fields = @($ui.SelectNodes('//node') | Where-Object { $_.class -match 'EditText' })
    if ($fields.Count -lt 2) { throw 'profile screen not found' }

    Tap-Node $fields[0]
    Start-Sleep -Milliseconds 400
    & $adb shell input text ($name -replace ' ', '%s')
    Start-Sleep -Milliseconds 300

    Tap-Node $fields[1]
    Start-Sleep -Milliseconds 400
    & $adb shell input text "$budget"
    Start-Sleep -Milliseconds 300
    & $adb shell input keyevent 4
    Start-Sleep -Milliseconds 500

    Tap-Text 'Start tracking'
    Start-Sleep -Seconds 3
}

function Add-Expense([int]$amount, [string]$merchant, [string]$category, [int]$daysBack) {
    $add = Find-Text 'Add expense'
    if (-not $add) { throw "not on Home (no 'Add expense')" }
    Tap-Node $add
    Start-Sleep -Milliseconds 900

    $ui = Get-Ui
    $fields = @($ui.SelectNodes('//node') | Where-Object { $_.class -match 'EditText' })
    if ($fields.Count -lt 2) { throw 'add-expense form not found' }

    Tap-Node $fields[0]
    Start-Sleep -Milliseconds 350
    & $adb shell input text "$amount"
    Start-Sleep -Milliseconds 250

    Tap-Node $fields[1]
    Start-Sleep -Milliseconds 350
    # input text cannot send a space; %s is its escape for one.
    & $adb shell input text ($merchant -replace ' ', '%s')
    Start-Sleep -Milliseconds 250
    & $adb shell input keyevent 4
    Start-Sleep -Milliseconds 300

    Tap-Text $category
    Start-Sleep -Milliseconds 400

    for ($i = 0; $i -lt $daysBack; $i++) { Tap-Desc 'Previous'; Start-Sleep -Milliseconds 60 }

    Tap-Text 'Save expense'
    Start-Sleep -Milliseconds 1400
    Write-Host ("  {0,-16} {1,8}  {2,-14} -{3}d" -f $merchant, $amount, $category, $daysBack)
}

# Places on a campus strip: plausible for a student's ledger, and spread across three months so the
# Half-year trend has more than one bar.
$rows = @(
    @{ amount = 18000;  merchant = 'Kantin Teknik';  category = 'Dining';        days = 0  },
    @{ amount = 43500;  merchant = 'Indomaret';      category = 'Groceries';     days = 1  },
    @{ amount = 22000;  merchant = 'Kopi Kenangan';  category = 'Dining';        days = 2  },
    @{ amount = 15000;  merchant = 'Gojek';          category = 'Transport';     days = 3  },
    @{ amount = 89000;  merchant = 'Gramedia';       category = 'Shopping';      days = 5  },
    @{ amount = 50000;  merchant = 'Bioskop XXI';    category = 'Entertainment'; days = 8  },
    @{ amount = 65000;  merchant = 'Toko Buku';      category = 'Education';     days = 35 },
    @{ amount = 150000; merchant = 'Servis Laptop';  category = 'Bills';         days = 70 }
)

if (-not $KeepInstall) { Reset-App }
Complete-Onboarding -name 'Reva' -budget 2000000

Write-Host "seeding $($rows.Count) expenses"
foreach ($row in $rows) {
    Add-Expense -amount $row.amount -merchant $row.merchant -category $row.category -daysBack $row.days
}

Write-Host ''
Write-Host 'demo state ready: clean install, offline, budget Rp 2.000.000, 8 expenses.'
Write-Host 'Note: the app is signed out by design - History will read "Not signed in".'
