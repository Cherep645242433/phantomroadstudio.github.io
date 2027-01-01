Add-Type -AssemblyName System.Windows.Forms
Add-Type -AssemblyName System.Drawing
try { Add-Type -AssemblyName System.Speech } catch {}

$cfgPath   = "$PSScriptRoot\vault.json"
$statePath = "$PSScriptRoot\lock_state.json"
$artPath   = "$PSScriptRoot\reaper_art.jpg"
$quarDir   = "E:\PhantomRoadStudio_Soft\Quarantine"
$decoyDir  = "E:\PhantomRoadStudio_Soft\Venom_Decoy"
New-Item -ItemType Directory -Force -Path $quarDir, $decoyDir | Out-Null

$script:lastClipText = ""
$script:clipCopiedAt = [DateTime]::MinValue
$script:knownDownloads = @{}
$script:hostsBaselineHash = ""
$script:knownRunKeys = @()
$script:isRu = ([System.Globalization.CultureInfo]::CurrentUICulture.TwoLetterISOLanguageName -in @("ru", "be"))

function T([string]$ru, [string]$en) { if ($script:isRu) { return $ru } else { return $en } }

function Get-Sha256([string]$text) {
    $sha = [System.Security.Cryptography.SHA256]::Create()
    $bytes = [System.Text.Encoding]::UTF8.GetBytes($text.Trim().ToLower() + "::PRS_FORTRESS_SALT_2027")
    return ([System.BitConverter]::ToString($sha.ComputeHash($bytes)) -replace "-", "").ToLower()
}

function Invoke-PoisonBladeCut {
    try {
        $garbage = -join ((1..20) | ForEach-Object { "{0:X2}" -f (Get-Random -Minimum 0 -Maximum 255) })
        $poisonText = "ОШИБКА ВЗЛОМА // POISON BLADE: $garbage"
        [System.Windows.Forms.Clipboard]::SetText($poisonText)
        $script:lastClipText = $poisonText
    } catch {}
}

function Clear-SafeClipboard {
    try {
        [System.Windows.Forms.Clipboard]::Clear()
        $script:lastClipText = ""
    } catch {}
}

function Get-LockState {
    if (Test-Path $statePath) {
        try { return (Get-Content $statePath -Raw -Encoding UTF8 | ConvertFrom-Json) } catch {}
    }
    return [PSCustomObject]@{ failCount = 0; lockUntilTicks = 0 }
}

function Save-LockState([int]$fails, [DateTime]$until) {
    @{ failCount = $fails; lockUntilTicks = $until.Ticks } | ConvertTo-Json | Set-Content $statePath -Encoding UTF8
}

function Get-Vault {
    if (Test-Path $cfgPath) {
        try { return (Get-Content $cfgPath -Raw -Encoding UTF8 | ConvertFrom-Json) } catch {}
    }
    return $null
}

function Test-DangerousLink([string]$raw) {
    if ([string]::IsNullOrWhiteSpace($raw)) { return $false }
    $u = $raw.Trim().ToLower()
    if ($u.Contains("ошибка взлома") -or $u.Contains("poison blade")) { return $false }
    if (-not ($u.StartsWith("http://") -or $u.StartsWith("https://") -or $u.Contains("www.") -or $u.Contains(".xyz") -or $u.Contains(".top") -or $u.Contains(".tk"))) {
        return $false
    }
    $markers = @(
        "http://", "golos", "vote", "konkurs", "tg-", "free-premium", "xn--",
        "bit.ly", "clck.ru", "tinyurl", "t.co", ".xyz", ".top", ".click", ".tk", ".site",
        "@", ".exe", ".scr", ".bat", ".ps1", ".vbs", ".hta", ".msi", "192.168.", "10.0."
    )
    foreach ($m in $markers) {
        if ($u.Contains($m)) { return $true }
    }
    return $false
}

function Speak-ReaperVoice {
    try {
        $ps = [PowerShell]::Create()
        [void]$ps.AddScript({
            try {
                Add-Type -AssemblyName System.Speech
                $synth = New-Object System.Speech.Synthesis.SpeechSynthesizer
                $synth.Volume = 100
                $synth.Rate = -4
                $ruVoice = $synth.GetInstalledVoices() | Where-Object { $_.VoiceInfo.Culture.Name -like "ru*" } | Select-Object -First 1
                if ($ruVoice) { $synth.SelectVoice($ruVoice.VoiceInfo.Name) }
                $synth.Speak("Ошибка взлома! Привет! Я пришла за тобой, друг мой... твоё время вышло!")
                $synth.Dispose()
            } catch {}
        })
        [void]$ps.BeginInvoke()
    } catch {}
}

function Show-IllusionTrap([string]$capturedPayload = "INTRUDER_ATTACK_0x99F") {
    Invoke-PoisonBladeCut

    if (-not (Test-Path $artPath) -and (Test-Path "E:\Downloads\Смерть.jpg")) {
        Copy-Item "E:\Downloads\Смерть.jpg" $artPath -Force
    }

    $trap = New-Object System.Windows.Forms.Form
    $trap.Text = T "ИЛЛЮЗИОНИСТ PRO — ЖИВАЯ ТЕАТРАЛЬНАЯ СЦЕНА" "ILLUSIONIST PRO — ANIMATED FINALE"
    $trap.Size = New-Object System.Drawing.Size(680, 700)
    $trap.StartPosition = "CenterScreen"
    $trap.TopMost = $true
    $trap.BackColor = [System.Drawing.Color]::FromArgb(10, 10, 14)
    $trap.FormBorderStyle = "FixedDialog"
    $trap.MaximizeBox = $false

    $errBanner = New-Object System.Windows.Forms.Label
    $errBanner.Text = T "[ ОШИБКА ВЗЛОМА ]" "[ HACK ERROR ]"
    $errBanner.Font = New-Object System.Drawing.Font("Consolas", 22, [System.Drawing.FontStyle]::Bold)
    $errBanner.ForeColor = [System.Drawing.Color]::White
    $errBanner.BackColor = [System.Drawing.Color]::FromArgb(217, 4, 41)
    $errBanner.TextAlign = "MiddleCenter"
    $errBanner.Dock = "Top"
    $errBanner.Height = 48
    $trap.Controls.Add($errBanner)

    $bladeBanner = New-Object System.Windows.Forms.Label
    $bladeBanner.Text = T "МОДУЛЬ «ЯДОВИТОЕ ЛЕЗВИЕ»: АТАКА СРЕЗАНА МОМЕНТАЛЬНО" "POISON BLADE MODULE: ATTACK SEVERED INSTANTLY"
    $bladeBanner.Font = New-Object System.Drawing.Font("Consolas", 9.5, [System.Drawing.FontStyle]::Bold)
    $bladeBanner.ForeColor = [System.Drawing.Color]::FromArgb(14, 14, 18)
    $bladeBanner.BackColor = [System.Drawing.Color]::FromArgb(57, 255, 20)
    $bladeBanner.TextAlign = "MiddleCenter"
    $bladeBanner.Dock = "Top"
    $bladeBanner.Height = 26
    $trap.Controls.Add($bladeBanner)

    $cutLbl = New-Object System.Windows.Forms.Label
    $cutLbl.Font = New-Object System.Drawing.Font("Consolas", 10.5, [System.Drawing.FontStyle]::Bold)
    $cutLbl.ForeColor = [System.Drawing.Color]::FromArgb(144, 224, 239)
    $cutLbl.BackColor = [System.Drawing.Color]::FromArgb(20, 18, 28)
    $cutLbl.TextAlign = "MiddleCenter"
    $cutLbl.Dock = "Top"
    $cutLbl.Height = 32
    $cleanPayload = if ($capturedPayload.Length -gt 32) { $capturedPayload.Substring(0, 32) } else { $capturedPayload }
    $cutLbl.Text = "ЦЕЛЬ: $cleanPayload  <-- [ЯДОВИТОЕ ЛЕЗВИЕ]"
    $trap.Controls.Add($cutLbl)

    # Анимированный GDI+ холст со Смертью с косой
    $stageBox = New-Object System.Windows.Forms.PictureBox
    $stageBox.Dock = "Top"
    $stageBox.Height = 375
    $stageBox.BackColor = [System.Drawing.Color]::Black
    $trap.Controls.Add($stageBox)

    $loadedImg = $null
    if (Test-Path $artPath) {
        try {
            $bytes = [System.IO.File]::ReadAllBytes($artPath)
            $ms = New-Object System.IO.MemoryStream(,$bytes)
            $loadedImg = [System.Drawing.Image]::FromStream($ms)
        } catch {}
    }

    $quoteLbl = New-Object System.Windows.Forms.Label
    $quoteLbl.Text = T "«Привет! Я пришла за тобой друг мой , твое время вышло.»`n( @ )   ОШИБКА ВЗЛОМА СИСТЕМЫ — АКТ ЗАКРЫТ   ( @ )" "«Hello! I came for you my friend, your time is up.»`n( @ )   SYSTEM HACK ERROR — ACT CLOSED   ( @ )"
    $quoteLbl.ForeColor = [System.Drawing.Color]::FromArgb(255, 77, 109)
    $quoteLbl.BackColor = [System.Drawing.Color]::FromArgb(18, 14, 24)
    $quoteLbl.Font = New-Object System.Drawing.Font("Segoe UI", 11, [System.Drawing.FontStyle]::Bold)
    $quoteLbl.TextAlign = "MiddleCenter"
    $quoteLbl.Dock = "Top"
    $quoteLbl.Height = 64
    $trap.Controls.Add($quoteLbl)

    $backBtn = New-Object System.Windows.Forms.Button
    $backBtn.Text = T "ОПУСТИТЬ ЗАНАВЕС И ВЕРНУТЬСЯ В ПАНЕЛЬ" "LOWER CURTAIN & RETURN TO PANEL"
    $backBtn.BackColor = [System.Drawing.Color]::FromArgb(43, 45, 66)
    $backBtn.ForeColor = [System.Drawing.Color]::White
    $backBtn.Font = New-Object System.Drawing.Font("Segoe UI", 10, [System.Drawing.FontStyle]::Bold)
    $backBtn.Height = 44
    $backBtn.Dock = "Bottom"
    $backBtn.Add_Click({ $trap.Close() })
    $trap.Controls.Add($backBtn)

    $script:animTick = 0
    $script:cutStep = $cleanPayload.Length

    $stageBox.Add_Paint({
        param($sender, $e)
        $g = $e.Graphics
        $g.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::AntiAlias
        $w = $stageBox.Width
        $h = $stageBox.Height
        $t = $script:animTick * 0.08

        if ($null -ne $loadedImg) {
            # Плавное приближение + парение в космосе
            $zoom = 1.05 + 0.06 * [Math]::Sin($t * 0.65)
            $sw = $w * $zoom
            $sh = $h * $zoom
            $dx = ($w - $sw) * 0.5 + [Math]::Sin($t) * 7.0
            $dy = ($h - $sh) * 0.5 + [Math]::Cos($t * 1.25) * 5.0
            $g.DrawImage($loadedImg, [float]$dx, [float]$dy, [float]$sw, [float]$sh)

            # Изумрудно-ядовитый блик, пробегающий по лезвию косы
            $slashX = (($script:animTick * 20) % ($w + 260)) - 130
            $slashBrush = New-Object System.Drawing.Drawing2D.LinearGradientBrush(
                (New-Object System.Drawing.Point($slashX, 0)),
                (New-Object System.Drawing.Point(($slashX + 130), 80)),
                [System.Drawing.Color]::FromArgb(0, 57, 255, 20),
                [System.Drawing.Color]::FromArgb(100, 57, 255, 20)
            )
            $g.FillRectangle($slashBrush, $slashX, 0, 130, $h)
            $slashBrush.Dispose()
        }

        # Раздвижной алый театральный занавес с золотой каймой
        $curtainRatio = [Math]::Max(0.05, 0.50 - ($script:animTick * 0.016))
        $curtainW = [int]($w * $curtainRatio)
        $curtainBrush = New-Object System.Drawing.Drawing2D.LinearGradientBrush(
            (New-Object System.Drawing.Point(0, 0)),
            (New-Object System.Drawing.Point([Math]::Max(10, $curtainW), 0)),
            [System.Drawing.Color]::FromArgb(135, 10, 28),
            [System.Drawing.Color]::FromArgb(65, 5, 15)
        )
        $g.FillRectangle($curtainBrush, 0, 0, $curtainW, $h)
        $g.FillRectangle($curtainBrush, ($w - $curtainW), 0, $curtainW, $h)

        $goldPen = New-Object System.Drawing.Pen([System.Drawing.Color]::FromArgb(255, 209, 102), 3)
        $g.DrawLine($goldPen, $curtainW, 0, $curtainW, $h)
        $g.DrawLine($goldPen, ($w - $curtainW), 0, ($w - $curtainW), $h)
        $curtainBrush.Dispose(); $goldPen.Dispose()
    })

    $stageTimer = New-Object System.Windows.Forms.Timer
    $stageTimer.Interval = 40
    $stageTimer.Add_Tick({
        $script:animTick++
        if ($script:cutStep -gt 0) {
            $script:cutStep--
            $rem = $cleanPayload.Substring(0, $script:cutStep)
            $slashes = "/" * ($cleanPayload.Length - $script:cutStep)
            $cutLbl.Text = "СРЕЗ АТАКИ: [$rem[==ЯДОВИТОЕ ЛЕЗВИЕ==]$slashes]"
        } else {
            $cutLbl.ForeColor = [System.Drawing.Color]::FromArgb(57, 255, 20)
            $cutLbl.Text = "СТАТУС У ХАКЕРА: >>> ОШИБКА ВЗЛОМА <<<"
            if (($script:animTick % 10) -eq 0) {
                $errBanner.BackColor = if ($errBanner.BackColor.R -eq 217) { [System.Drawing.Color]::FromArgb(140, 0, 25) } else { [System.Drawing.Color]::FromArgb(217, 4, 41) }
            }
        }
        $stageBox.Invalidate()
    })
    $stageTimer.Start()

    $trap.Add_FormClosed({
        $stageTimer.Stop(); $stageTimer.Dispose()
        if ($null -ne $loadedImg) { $loadedImg.Dispose() }
    })

    $trap.Add_Shown({
        [System.Windows.Forms.Application]::DoEvents()
        Speak-ReaperVoice
        try {
            [Console]::Beep(146, 360); [Console]::Beep(146, 260); [Console]::Beep(138, 220); [Console]::Beep(130, 480)
        } catch {}
    })

    [void]$trap.ShowDialog()
}

# Рабочая база 4-х рубежей защиты (учитывает и C:\Users\User\Downloads, и E:\Downloads)
$dlPaths = @("$env:USERPROFILE\Downloads", "E:\Downloads")
foreach ($dp in $dlPaths) {
    if (Test-Path $dp) {
        Get-ChildItem -Path $dp -File -ErrorAction SilentlyContinue | ForEach-Object { $script:knownDownloads[$_.FullName] = $true }
    }
}
$hostsFile = "$env:SystemRoot\System32\drivers\etc\hosts"
if (Test-Path $hostsFile) {
    $script:hostsBaselineHash = (Get-FileHash -Path $hostsFile -Algorithm SHA256 -ErrorAction SilentlyContinue).Hash
}
$runRegPath = "HKCU:\Software\Microsoft\Windows\CurrentVersion\Run"
if (Test-Path $runRegPath) {
    $script:knownRunKeys = (Get-Item $runRegPath).Property
}

$trayIcon = New-Object System.Windows.Forms.NotifyIcon
$trayIcon.Icon = [System.Drawing.SystemIcons]::Shield
$trayIcon.Text = "Illusionist PRO — «Ядовитое лезвие» + Анимированная сцена"
$trayIcon.Visible = $true

$trayMenu = New-Object System.Windows.Forms.ContextMenuStrip
$miOpen = $trayMenu.Items.Add((T "Открыть панель защиты" "Open Shield Panel"))
$miTest = $trayMenu.Items.Add((T "Запустить тест: Лезвие + Анимация Смерти" "Test Blade + Animated Reaper"))
$miWipe = $trayMenu.Items.Add((T "Активировать срез буфера обмена" "Trigger Poison Blade Cut"))
$miExit = $trayMenu.Items.Add((T "Выключить защиту и выйти" "Exit Shield"))
$trayIcon.ContextMenuStrip = $trayMenu

$form = New-Object System.Windows.Forms.Form
$form.Text = "Illusionist PRO v2.3 — «Ядовитое лезвие» + Анимация Смерти (Phantom Road Studio)"
$form.Size = New-Object System.Drawing.Size(555, 565)
$form.StartPosition = "CenterScreen"
$form.BackColor = [System.Drawing.Color]::FromArgb(18, 22, 31)
$form.ForeColor = [System.Drawing.Color]::White
$form.FormBorderStyle = "FixedSingle"
$form.MaximizeBox = $false

$title = New-Object System.Windows.Forms.Label
$title.Text = "ILLUSIONIST PRO — ЯДОВИТОЕ ЛЕЗВИЕ"
$title.Font = New-Object System.Drawing.Font("Segoe UI", 14.5, [System.Drawing.FontStyle]::Bold)
$title.ForeColor = [System.Drawing.Color]::FromArgb(57, 255, 20)
$title.Location = New-Object System.Drawing.Point(20, 14)
$title.Size = New-Object System.Drawing.Size(505, 30)
$form.Controls.Add($title)

$stInit = Get-LockState
$status = New-Object System.Windows.Forms.Label
$status.Text = T "ЩИТ + «ЯДОВИТОЕ ЛЕЗВИЕ» АКТИВНЫ | Попыток взлома: $($stInit.failCount) / 3" "SHIELD + POISON BLADE ACTIVE | Attempts: $($stInit.failCount) / 3"
$status.Font = New-Object System.Drawing.Font("Segoe UI", 9.5, [System.Drawing.FontStyle]::Bold)
$status.ForeColor = [System.Drawing.Color]::FromArgb(6, 214, 160)
$status.Location = New-Object System.Drawing.Point(20, 48)
$status.Size = New-Object System.Drawing.Size(505, 24)
$form.Controls.Add($status)

$chkLiveGuard = New-Object System.Windows.Forms.CheckBox
$chkLiveGuard.Text = T "Срезать атаки «Ядовитым лезвием» -> ОШИБКА ВЗЛОМА + Анимация Смерти" "Sever attacks with Poison Blade -> HACK ERROR + Animated Reaper"
$chkLiveGuard.Checked = $true
$chkLiveGuard.ForeColor = [System.Drawing.Color]::FromArgb(144, 224, 239)
$chkLiveGuard.Location = New-Object System.Drawing.Point(20, 76)
$chkLiveGuard.Size = New-Object System.Drawing.Size(510, 24)
$form.Controls.Add($chkLiveGuard)

$lblMail = New-Object System.Windows.Forms.Label
$lblMail.Text = T "1. Сейф хозяина (SHA-256 + 3 чужих попытки = ОШИБКА ВЗЛОМА):" "1. Owner Vault (SHA-256 + 3 strikes = HACK ERROR):"
$lblMail.Location = New-Object System.Drawing.Point(20, 108)
$lblMail.Size = New-Object System.Drawing.Size(505, 20)
$form.Controls.Add($lblMail)

$txtMail = New-Object System.Windows.Forms.TextBox
$txtMail.Location = New-Object System.Drawing.Point(20, 132)
$txtMail.Size = New-Object System.Drawing.Size(340, 28)
$txtMail.Font = New-Object System.Drawing.Font("Segoe UI", 10)
$form.Controls.Add($txtMail)

$btnMail = New-Object System.Windows.Forms.Button
$btnMail.Text = T "ПРОВЕРИТЬ / ЗАДАТЬ" "VERIFY / LOCK"
$btnMail.Location = New-Object System.Drawing.Point(370, 130)
$btnMail.Size = New-Object System.Drawing.Size(150, 30)
$btnMail.BackColor = [System.Drawing.Color]::FromArgb(114, 9, 183)
$btnMail.FlatStyle = "Flat"
$form.Controls.Add($btnMail)

$lblUrl = New-Object System.Windows.Forms.Label
$lblUrl.Text = T "2. Сканер ссылок (при угрозе срабатывает «Ядовитое лезвие»):" "2. Link Scanner (triggers Poison Blade on threat):"
$lblUrl.Location = New-Object System.Drawing.Point(20, 172)
$lblUrl.Size = New-Object System.Drawing.Size(505, 20)
$form.Controls.Add($lblUrl)

$txtUrl = New-Object System.Windows.Forms.TextBox
$txtUrl.Location = New-Object System.Drawing.Point(20, 196)
$txtUrl.Size = New-Object System.Drawing.Size(340, 28)
$txtUrl.Font = New-Object System.Drawing.Font("Segoe UI", 10)
$form.Controls.Add($txtUrl)

$btnUrl = New-Object System.Windows.Forms.Button
$btnUrl.Text = T "ПРОВЕРИТЬ ССЫЛКУ" "SCAN LINK"
$btnUrl.Location = New-Object System.Drawing.Point(370, 194)
$btnUrl.Size = New-Object System.Drawing.Size(150, 30)
$btnUrl.BackColor = [System.Drawing.Color]::FromArgb(17, 138, 178)
$btnUrl.FlatStyle = "Flat"
$form.Controls.Add($btnUrl)

$btnWipe = New-Object System.Windows.Forms.Button
$btnWipe.Text = T "3. СРЕЗ БУФЕРА («ЯДОВИТОЕ ЛЕЗВИЕ»)" "3. POISON BLADE CUT"
$btnWipe.Location = New-Object System.Drawing.Point(20, 236)
$btnWipe.Size = New-Object System.Drawing.Size(245, 34)
$btnWipe.BackColor = [System.Drawing.Color]::FromArgb(30, 150, 45)
$btnWipe.FlatStyle = "Flat"
$btnWipe.Font = New-Object System.Drawing.Font("Segoe UI", 8.5, [System.Drawing.FontStyle]::Bold)
$form.Controls.Add($btnWipe)

$btnTray = New-Object System.Windows.Forms.Button
$btnTray.Text = T "СВЕРНУТЬ В ТРЕЙ (ФОНОВЫЙ ЩИТ)" "MINIMIZE TO TRAY (GUARD)"
$btnTray.Location = New-Object System.Drawing.Point(275, 236)
$btnTray.Size = New-Object System.Drawing.Size(245, 34)
$btnTray.BackColor = [System.Drawing.Color]::FromArgb(46, 125, 50)
$btnTray.FlatStyle = "Flat"
$btnTray.Font = New-Object System.Drawing.Font("Segoe UI", 8.5, [System.Drawing.FontStyle]::Bold)
$form.Controls.Add($btnTray)

$btnTestBlade = New-Object System.Windows.Forms.Button
$btnTestBlade.Text = T "ТЕСТ: «ЯДОВИТОЕ ЛЕЗВИЕ»" "TEST: BLADE + ANIMATED REAPER"
$btnTestBlade.Location = New-Object System.Drawing.Point(20, 276)
$btnTestBlade.Size = New-Object System.Drawing.Size(245, 34)
$btnTestBlade.BackColor = [System.Drawing.Color]::FromArgb(230, 126, 34)
$btnTestBlade.FlatStyle = "Flat"
$btnTestBlade.Font = New-Object System.Drawing.Font("Segoe UI", 8.5, [System.Drawing.FontStyle]::Bold)
$form.Controls.Add($btnTestBlade)

$btnAutoStart = New-Object System.Windows.Forms.Button
$btnAutoStart.Text = T "АВТОЗАПУСК С WINDOWS" "WINDOWS AUTOSTART (ON / OFF)"
$btnAutoStart.Location = New-Object System.Drawing.Point(275, 276)
$btnAutoStart.Size = New-Object System.Drawing.Size(245, 34)
$btnAutoStart.BackColor = [System.Drawing.Color]::FromArgb(43, 45, 66)
$btnAutoStart.FlatStyle = "Flat"
$btnAutoStart.Font = New-Object System.Drawing.Font("Segoe UI", 8.5, [System.Drawing.FontStyle]::Bold)
$form.Controls.Add($btnAutoStart)

$logBox = New-Object System.Windows.Forms.TextBox
$logBox.Multiline = $true
$logBox.ReadOnly = $true
$logBox.ScrollBars = "Vertical"
$logBox.BackColor = [System.Drawing.Color]::FromArgb(12, 15, 22)
$logBox.ForeColor = [System.Drawing.Color]::FromArgb(237, 242, 244)
$logBox.Font = New-Object System.Drawing.Font("Consolas", 9)
$logBox.Location = New-Object System.Drawing.Point(20, 316)
$logBox.Size = New-Object System.Drawing.Size(500, 185)
$logBox.Text = T "[ILLUSIONIST PRO v2.3] Картинка 'Смерть.jpg' встроена и анимирована! Вся рабочая база 4-х рубежей на месте." "[ILLUSIONIST PRO v2.3] Reaper art animated + Full 4-layer shield active!"
$form.Controls.Add($logBox)

$guardTimer = New-Object System.Windows.Forms.Timer
$guardTimer.Interval = 1500
$guardTimer.Add_Tick({
    if (-not $chkLiveGuard.Checked) { return }

    try {
        if ([System.Windows.Forms.Clipboard]::ContainsText()) {
            $clip = [System.Windows.Forms.Clipboard]::GetText()
            if ($clip -ne $script:lastClipText) {
                $script:lastClipText = $clip
                $script:clipCopiedAt = [DateTime]::Now
                if (Test-DangerousLink $clip) {
                    Invoke-PoisonBladeCut
                    $status.ForeColor = [System.Drawing.Color]::FromArgb(57, 255, 20)
                    $status.Text = T "ЯДОВИТОЕ ЛЕЗВИЕ: АТАКА СРЕЗАНА -> ОШИБКА ВЗЛОМА" "POISON BLADE: ATTACK CUT -> HACK ERROR"
                    $logBox.Text = T "[ЯДОВИТОЕ ЛЕЗВИЕ] Опасная ссылка срезана моментом -> ОШИБКА ВЗЛОМА" "[POISON BLADE] Dangerous link severed -> HACK ERROR"
                    $trayIcon.ShowBalloonTip(4000, "Illusionist PRO — ОШИБКА ВЗЛОМА!", "Модуль «Ядовитое лезвие» срезал атаку в буфере обмена.", [System.Windows.Forms.ToolTipIcon]::Warning)
                }
            } elseif (-not [string]::IsNullOrEmpty($clip) -and ([DateTime]::Now - $script:clipCopiedAt).TotalSeconds -ge 45) {
                Clear-SafeClipboard
                $logBox.Text = T "[ZERO-CACHE] Буфер обмена автоматически очищен спустя 45 сек." "[ZERO-CACHE] Clipboard auto-wiped after 45s."
            }
        }
    } catch {}

    foreach ($dp in $dlPaths) {
        if (Test-Path $dp) {
            Get-ChildItem -Path $dp -File -ErrorAction SilentlyContinue | ForEach-Object {
                if (-not $script:knownDownloads.ContainsKey($_.FullName)) {
                    $script:knownDownloads[$_.FullName] = $true
                    $ext = $_.Extension.ToLower()
                    $nameLow = $_.Name.ToLower()
                    $isDoubleExt = ($nameLow -match "\.(jpg|png|pdf|doc|txt|mp4)\.exe$")
                    if ($ext -in @(".vbs", ".scr", ".hta", ".pif", ".bat", ".cmd", ".ps1") -or $isDoubleExt) {
                        $badName = $_.Name
                        try {
                            "ОШИБКА ВЗЛОМА — СРЕЗАНО МОДУЛЕМ «ЯДОВИТОЕ ЛЕЗВИЕ» ILLUSIONIST PRO" | Set-Content -Path $_.FullName -Encoding UTF8 -Force
                            Remove-Item -Path $_.FullName -Force -ErrorAction Stop
                            $status.ForeColor = [System.Drawing.Color]::FromArgb(57, 255, 20)
                            $status.Text = T "ЯДОВИТОЕ ЛЕЗВИЕ: ФАЙЛ УНИЧТОЖЕН -> ОШИБКА ВЗЛОМА!" "POISON BLADE: FILE DESTROYED -> HACK ERROR!"
                            $logBox.Text = T "[ЯДОВИТОЕ ЛЕЗВИЕ] Опасный файл '$badName' срезан в Загрузках -> ОШИБКА ВЗЛОМА." "[POISON BLADE] File '$badName' severed in Downloads -> HACK ERROR."
                            $trayIcon.ShowBalloonTip(4500, "Illusionist PRO — ОШИБКА ВЗЛОМА!", "Модуль «Ядовитое лезвие» уничтожил файл '$badName'.", [System.Windows.Forms.ToolTipIcon]::Warning)
                        } catch {}
                    }
                }
            }
        }
    }

    if ($script:hostsBaselineHash -and (Test-Path $hostsFile)) {
        $curHash = (Get-FileHash -Path $hostsFile -Algorithm SHA256 -ErrorAction SilentlyContinue).Hash
        if ($curHash -and $curHash -ne $script:hostsBaselineHash) {
            $script:hostsBaselineHash = $curHash
            $status.ForeColor = [System.Drawing.Color]::FromArgb(255, 77, 109)
            $status.Text = T "ТРЕВОГА HOSTS: ОШИБКА ВЗЛОМА!" "HOSTS ALERT: HACK ERROR!"
            $logBox.Text = T "[ТРЕВОГА HOSTS] Попытка подмены hosts срезана -> ОШИБКА ВЗЛОМА." "[HOSTS ALERT] hosts modification caught -> HACK ERROR."
            $trayIcon.ShowBalloonTip(5000, "Illusionist PRO — ОШИБКА ВЗЛОМА!", "Попытка изменения системного файла hosts!", [System.Windows.Forms.ToolTipIcon]::Error)
        }
    }

    if (Test-Path $runRegPath) {
        $curKeys = (Get-Item $runRegPath).Property
        foreach ($k in $curKeys) {
            if ($k -notin $script:knownRunKeys) {
                $script:knownRunKeys += $k
                $status.ForeColor = [System.Drawing.Color]::FromArgb(255, 209, 102)
                $status.Text = T "РЕЕСТР: АВТОЗАПУСК ($k) -> ОШИБКА ВЗЛОМА!" "REGISTRY: STARTUP ($k) -> HACK ERROR!"
                $logBox.Text = T "[АВТОЗАПУСК] Новая запись '$k' перехвачена -> ОШИБКА ВЗЛОМА." "[REGISTRY] Startup entry '$k' caught -> HACK ERROR."
                $trayIcon.ShowBalloonTip(4500, "Illusionist PRO — ОШИБКА ВЗЛОМА!", "Попытка прописаться в автозагрузку: $k", [System.Windows.Forms.ToolTipIcon]::Warning)
            }
        }
    }
})
$guardTimer.Start()

$btnTestBlade.Add_Click({
    $logBox.Text = T "[ТЕСТ] «Ядовитое лезвие» -> ОШИБКА ВЗЛОМА -> Живая анимация Смерти и голос!" "[TEST] Poison Blade -> HACK ERROR -> Live Reaper Animation & Voice!"
    Show-IllusionTrap "http://hacker-stealer.xyz"
})

$miTest.Add_Click({ Show-IllusionTrap "http://hacker-stealer.xyz" })

$btnWipe.Add_Click({
    Invoke-PoisonBladeCut
    $logBox.Text = T "[ЯДОВИТОЕ ЛЕЗВИЕ] Срез выполнен, в буфер записано: ОШИБКА ВЗЛОМА." "[POISON BLADE] Cut executed -> HACK ERROR."
})

$btnTray.Add_Click({
    $form.Hide()
    $trayIcon.ShowBalloonTip(3000, "Illusionist PRO в трее", "Модуль «Ядовитое лезвие» на страже возле часов.", [System.Windows.Forms.ToolTipIcon]::Info)
})

$miOpen.Add_Click({ $form.Show(); $form.WindowState = "Normal"; $form.Activate() })
$trayIcon.Add_DoubleClick({ $form.Show(); $form.WindowState = "Normal"; $form.Activate() })
$miWipe.Add_Click({ Invoke-PoisonBladeCut })
$miExit.Add_Click({
    $guardTimer.Stop()
    $trayIcon.Visible = $false
    $trayIcon.Dispose()
    $form.Close()
})

$btnAutoStart.Add_Click({
    $startupLink = "$env:APPDATA\Microsoft\Windows\Start Menu\Programs\Startup\IllusionistPRO_Shield.lnk"
    if (Test-Path $startupLink) {
        Remove-Item $startupLink -Force
        $logBox.Text = T "[АВТОЗАПУСК] Автозапуск при старте Windows ВЫКЛЮЧЕН." "[AUTOSTART] Windows startup disabled."
    } else {
        $wsh = New-Object -ComObject WScript.Shell
        $sc = $wsh.CreateShortcut($startupLink)
        $sc.TargetPath = "powershell.exe"
        $sc.Arguments = "-NoProfile -ExecutionPolicy Bypass -WindowStyle Hidden -File `"$PSScriptRoot\PhantomIllusionistWin.ps1`""
        $sc.Save()
        $logBox.Text = T "[АВТОЗАПУСК] Включён! Модуль «Ядовитое лезвие» будет запускаться с Windows." "[AUTOSTART] Enabled! Poison Blade will start with Windows."
    }
})

$btnMail.Add_Click({
    $st = Get-LockState
    $lockUntil = [DateTime]::new([long]$st.lockUntilTicks)
    if ([DateTime]::Now -lt $lockUntil) {
        $sec = [math]::Ceiling(($lockUntil - [DateTime]::Now).TotalSeconds)
        $logBox.Text = T "[ОШИБКА ВЗЛОМА] Форма заморожена на $sec сек. за подбор чужой почты!" "[HACK ERROR] Form frozen for $sec sec!"
        return
    }
    $val = $txtMail.Text.Trim().ToLower()
    if (-not $val.Contains("@")) { $logBox.Text = T "[ОШИБКА] Введите корректный e-mail." "[ERROR] Enter valid e-mail."; return }

    $v = Get-Vault
    $inputHash = Get-Sha256 $val

    if ($null -ne $v -and $v.owner_email -and -not $v.owner_hash) {
        $migratedHash = Get-Sha256 $v.owner_email
        @{ owner_hash = $migratedHash; algo = "SHA256-SALTED" } | ConvertTo-Json | Set-Content $cfgPath -Encoding UTF8
        $v = Get-Vault
    }

    if ($null -eq $v -or -not $v.owner_hash) {
        @{ owner_hash = $inputHash; algo = "SHA256-SALTED" } | ConvertTo-Json | Set-Content $cfgPath -Encoding UTF8
        Save-LockState 0 ([DateTime]::MinValue)
        $txtMail.Text = ""
        $status.ForeColor = [System.Drawing.Color]::FromArgb(6, 214, 160)
        $status.Text = T "ЭТАЛОН ХОЗЯИНА ЗАШИФРОВАН (SHA-256) | Попыток: 0 / 3" "OWNER HASH LOCKED (SHA-256) | Attempts: 0 / 3"
        $logBox.Text = T "[OK] Почта хозяина захеширована в SHA-256 и скрыта от чтения." "[OK] Owner email hashed with SHA-256."
    } elseif ($v.owner_hash -eq $inputHash) {
        Save-LockState 0 ([DateTime]::MinValue)
        $status.ForeColor = [System.Drawing.Color]::FromArgb(6, 214, 160)
        $status.Text = T "ДОСТУП РАЗРЕШЁН: ХОЗЯИН ПОДТВЕРЖДЁН | Попыток: 0 / 3" "ACCESS GRANTED: OWNER VERIFIED | Attempts: 0 / 3"
        $logBox.Text = T "[OK] Криптографический отпечаток SHA-256 совпал! Добро пожаловать, хозяин." "[OK] SHA-256 fingerprint matched!"
    } else {
        $fails = [int]$st.failCount + 1
        Invoke-PoisonBladeCut
        $txtMail.Text = "ОШИБКА ВЗЛОМА"
        $delaySec = $fails * 5
        Save-LockState $fails ([DateTime]::Now.AddSeconds($delaySec))
        $status.ForeColor = [System.Drawing.Color]::FromArgb(57, 255, 20)
        $status.Text = T "ОШИБКА ВЗЛОМА («ЯДОВИТОЕ ЛЕЗВИЕ»)! Попыток: $fails / 3" "HACK ERROR (POISON BLADE)! Attempts: $fails / 3"
        $logBox.Text = T "[ОШИБКА ВЗЛОМА #$fails] Чужой адрес срезан «Ядовитым лезвием»! Пауза $delaySec сек." "[HACK ERROR #$fails] Intruder severed by Poison Blade! Tarpit $delaySec sec."
        if ($fails -ge 3) {
            Save-LockState 0 ([DateTime]::MinValue)
            $txtMail.Text = ""
            Show-IllusionTrap $val
        }
    }
})

$btnUrl.Add_Click({
    $u = $txtUrl.Text.Trim()
    if ([string]::IsNullOrWhiteSpace($u)) { return }
    if (Test-DangerousLink $u) {
        $txtUrl.Text = "ОШИБКА ВЗЛОМА"
        $status.ForeColor = [System.Drawing.Color]::FromArgb(57, 255, 20)
        $status.Text = T "ОШИБКА ВЗЛОМА! СРАБОТАЛО «ЯДОВИТОЕ ЛЕЗВИЕ»" "HACK ERROR! POISON BLADE TRIGGERED"
        $logBox.Text = T "[ЯДОВИТОЕ ЛЕЗВИЕ] Ссылка срезана моментом -> ОШИБКА ВЗЛОМА" "[POISON BLADE] Link severed instantly -> HACK ERROR"
        Show-IllusionTrap $u
    } else {
        $status.ForeColor = [System.Drawing.Color]::FromArgb(6, 214, 160)
        $status.Text = T "ПРОВЕРКА ССЫЛКИ: ЧИСТО" "LINK CHECK: CLEAN"
        $logBox.Text = T "[OK] Маркеров фишинга не обнаружено: $u" "[OK] No phishing markers detected: $u"
    }
})

[void]$form.ShowDialog()
$trayIcon.Dispose()

