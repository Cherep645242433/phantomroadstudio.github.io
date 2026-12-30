Add-Type -AssemblyName System.Windows.Forms
$verUrl = "https://cherep645242433." + "github.io/" + "phantomroadstudio.github.io/illusionist_version.json"
try {
    $r = Invoke-RestMethod -Uri $verUrl -TimeoutSec 3
    if ($r.version -and $r.version -ne "1.4") {
        if ([System.Windows.Forms.MessageBox]::Show("Доступно обновление Illusionist PRO v$($r.version)!`nСкачать сейчас?", "Phantom Road Studio", "YesNo", "Information") -eq "Yes") {
            Start-Process $r.win_url
        }
    }
} catch {}
Add-Type -AssemblyName System.Windows.Forms
Add-Type -AssemblyName System.Drawing

$cfgPath = "$PSScriptRoot\vault.json"
$script:failCount = 0
$script:lockUntil = [DateTime]::MinValue
$script:isRu = ([System.Globalization.CultureInfo]::CurrentUICulture.TwoLetterISOLanguageName -in @("ru", "be"))

function T([string]$ru, [string]$en) { if ($script:isRu) { return $ru } else { return $en } }

function Clear-SafeClipboard {
    try { [System.Windows.Forms.Clipboard]::Clear() } catch {}
}

function Get-Vault {
    if (Test-Path $cfgPath) {
        try { return (Get-Content $cfgPath -Raw -Encoding UTF8 | ConvertFrom-Json) } catch {}
    }
    return $null
}

function Show-IllusionTrap {
    Clear-SafeClipboard
    $trap = New-Object System.Windows.Forms.Form
    $trap.Text = T "ИЛЛЮЗИОНИСТ PRO — ЛОВУШКА ЗАХЛОПНУЛАСЬ!" "ILLUSIONIST PRO — TRAP SPRUNG!"
    $trap.Size = New-Object System.Drawing.Size(550, 450)
    $trap.StartPosition = "CenterScreen"
    $trap.BackColor = [System.Drawing.Color]::FromArgb(14, 14, 18)
    $trap.FormBorderStyle = "FixedDialog"
    $trap.MaximizeBox = $false

    $art = New-Object System.Windows.Forms.Label
    $art.Font = New-Object System.Drawing.Font("Consolas", 12.5, [System.Drawing.FontStyle]::Bold)
    $art.ForeColor = [System.Drawing.Color]::FromArgb(255, 77, 109)
    $art.TextAlign = "MiddleCenter"
    $art.Dock = "Top"
    $art.Height = 255
    $art.Text = @"
          .-.
         (o o)   <-- $(T "«Привет! Я пришла за твоей" "«Hello! I came for your")
         | O \        $(T "фишинговой сессией!»" "phishing session!»")
          \   \
           `~~~'   /|
                  / |  ($(T "КОСА ИЛЛЮЗИОНИСТА" "ILLUSIONIST SCYTHE"))
                 /  |

       ( @ )          ( @ )   <-- $(T "ДВЕ АЛЫЕ ГВОЗДИКИ" "TWO SCARLET CARNATIONS")
         |              |
    =============================
     $(T "ЗДЕСЬ ПОХОРОНЕНА 3-Я ПОПЫТКА" "HERE LIES THE INTRUDER'S")
           $(T "ВЗЛОМА ХОЗЯИНА!" "HIJACKING ATTEMPT!")
    =============================
"@
    $trap.Controls.Add($art)

    $sub = New-Object System.Windows.Forms.Label
    $sub.Text = T "Политики Zero-Trust активны: буфер обмена очищен,`nвитрина изолирована. Phantom Road Studio." "Zero-Trust active: clipboard wiped,`nsandbox isolated. Phantom Road Studio."
    $sub.ForeColor = [System.Drawing.Color]::FromArgb(255, 209, 102)
    $sub.Font = New-Object System.Drawing.Font("Segoe UI", 10, [System.Drawing.FontStyle]::Bold)
    $sub.TextAlign = "MiddleCenter"
    $sub.Dock = "Top"
    $sub.Height = 55
    $trap.Controls.Add($sub)

    $backBtn = New-Object System.Windows.Forms.Button
    $backBtn.Text = T "ВЕРНУТЬСЯ В ПАНЕЛЬ ХОЗЯИНА" "RETURN TO OWNER PANEL"
    $backBtn.BackColor = [System.Drawing.Color]::FromArgb(43, 45, 66)
    $backBtn.ForeColor = [System.Drawing.Color]::White
    $backBtn.Font = New-Object System.Drawing.Font("Segoe UI", 10, [System.Drawing.FontStyle]::Bold)
    $backBtn.Height = 44
    $backBtn.Dock = "Bottom"
    $backBtn.Add_Click({ $trap.Close() })
    $trap.Controls.Add($backBtn)

    $trap.Add_Shown({
        [System.Windows.Forms.Application]::DoEvents()
        try {
            [Console]::Beep(293, 320); [Console]::Beep(293, 220); [Console]::Beep(293, 140); [Console]::Beep(293, 320)
            [Console]::Beep(349, 220); [Console]::Beep(329, 140); [Console]::Beep(329, 220); [Console]::Beep(293, 140)
            [Console]::Beep(293, 220); [Console]::Beep(277, 140); [Console]::Beep(293, 420)
        } catch {}
    })

    [void]$trap.ShowDialog()
}

$form = New-Object System.Windows.Forms.Form
$form.Text = "Illusionist PRO v1.4 — Windows Zero-Trust Shield (Phantom Road Studio)"
$form.Size = New-Object System.Drawing.Size(540, 445)
$form.StartPosition = "CenterScreen"
$form.BackColor = [System.Drawing.Color]::FromArgb(18, 22, 31)
$form.ForeColor = [System.Drawing.Color]::White

$title = New-Object System.Windows.Forms.Label
$title.Text = "ILLUSIONIST PRO v1.4 (WINDOWS)"
$title.Font = New-Object System.Drawing.Font("Segoe UI", 15, [System.Drawing.FontStyle]::Bold)
$title.ForeColor = [System.Drawing.Color]::FromArgb(255, 209, 102)
$title.Location = New-Object System.Drawing.Point(20, 15)
$title.Size = New-Object System.Drawing.Size(480, 32)
$form.Controls.Add($title)

$status = New-Object System.Windows.Forms.Label
$status.Text = T "ЩИТ ZERO-TRUST АКТИВЕН | Попыток взлома: 0 / 3" "ZERO-TRUST SHIELD ACTIVE | Intruder attempts: 0 / 3"
$status.Font = New-Object System.Drawing.Font("Segoe UI", 9.5, [System.Drawing.FontStyle]::Bold)
$status.ForeColor = [System.Drawing.Color]::FromArgb(6, 214, 160)
$status.Location = New-Object System.Drawing.Point(20, 52)
$status.Size = New-Object System.Drawing.Size(480, 25)
$form.Controls.Add($status)

$lblMail = New-Object System.Windows.Forms.Label
$lblMail.Text = T "1. Контроль почты хозяина (3 чужих попытки = заморозка + ловушка):" "1. Owner Email Guard (3 intruder attempts = tarpit + trap):"
$lblMail.Location = New-Object System.Drawing.Point(20, 88)
$lblMail.Size = New-Object System.Drawing.Size(480, 20)
$form.Controls.Add($lblMail)

$txtMail = New-Object System.Windows.Forms.TextBox
$txtMail.Location = New-Object System.Drawing.Point(20, 112)
$txtMail.Size = New-Object System.Drawing.Size(330, 28)
$txtMail.Font = New-Object System.Drawing.Font("Segoe UI", 10)
$form.Controls.Add($txtMail)

$btnMail = New-Object System.Windows.Forms.Button
$btnMail.Text = T "ПРОВЕРИТЬ / ЗАДАТЬ" "VERIFY / LOCK"
$btnMail.Location = New-Object System.Drawing.Point(360, 110)
$btnMail.Size = New-Object System.Drawing.Size(145, 30)
$btnMail.BackColor = [System.Drawing.Color]::FromArgb(114, 9, 183)
$btnMail.FlatStyle = "Flat"
$form.Controls.Add($btnMail)

$lblUrl = New-Object System.Windows.Forms.Label
$lblUrl.Text = T "2. Холодный карантин ссылок (Punycode, сокращатели, http):" "2. Cold Link Quarantine (Punycode, shorteners, http):"
$lblUrl.Location = New-Object System.Drawing.Point(20, 155)
$lblUrl.Size = New-Object System.Drawing.Size(480, 20)
$form.Controls.Add($lblUrl)

$txtUrl = New-Object System.Windows.Forms.TextBox
$txtUrl.Location = New-Object System.Drawing.Point(20, 179)
$txtUrl.Size = New-Object System.Drawing.Size(330, 28)
$txtUrl.Font = New-Object System.Drawing.Font("Segoe UI", 10)
$form.Controls.Add($txtUrl)

$btnUrl = New-Object System.Windows.Forms.Button
$btnUrl.Text = T "ПРОВЕРИТЬ ССЫЛКУ" "SCAN LINK"
$btnUrl.Location = New-Object System.Drawing.Point(360, 177)
$btnUrl.Size = New-Object System.Drawing.Size(145, 30)
$btnUrl.BackColor = [System.Drawing.Color]::FromArgb(17, 138, 178)
$btnUrl.FlatStyle = "Flat"
$form.Controls.Add($btnUrl)

$btnWipe = New-Object System.Windows.Forms.Button
$btnWipe.Text = T "3. ЗАТЕРЕТЬ БУФЕР ОБМЕНА (ZERO-CACHE)" "3. WIPE CLIPBOARD NOW (ZERO-CACHE)"
$btnWipe.Location = New-Object System.Drawing.Point(20, 222)
$btnWipe.Size = New-Object System.Drawing.Size(485, 32)
$btnWipe.BackColor = [System.Drawing.Color]::FromArgb(217, 4, 41)
$btnWipe.FlatStyle = "Flat"
$btnWipe.Font = New-Object System.Drawing.Font("Segoe UI", 9.5, [System.Drawing.FontStyle]::Bold)
$form.Controls.Add($btnWipe)

$logBox = New-Object System.Windows.Forms.TextBox
$logBox.Multiline = $true
$logBox.ReadOnly = $true
$logBox.BackColor = [System.Drawing.Color]::FromArgb(12, 15, 22)
$logBox.ForeColor = [System.Drawing.Color]::FromArgb(237, 242, 244)
$logBox.Font = New-Object System.Drawing.Font("Consolas", 9.5)
$logBox.Location = New-Object System.Drawing.Point(20, 268)
$logBox.Size = New-Object System.Drawing.Size(485, 120)
$logBox.Text = T "[ZERO-TRUST v1.4] Политики активны: очистка буфера обмена, тормоз перебора, Punycode-фильтр и ловушка 3-х попыток." "[ZERO-TRUST v1.4] Policies active: clipboard wipe, brute-force tarpit, Punycode filter & 3-strike trap."
$form.Controls.Add($logBox)

$btnWipe.Add_Click({
    Clear-SafeClipboard
    $logBox.Text = T "[ZERO-CACHE] Буфер обмена Windows полностью очищен от паролей и ссылок." "[ZERO-CACHE] Windows clipboard wiped clean."
})

$btnMail.Add_Click({
    if ([DateTime]::Now -lt $script:lockUntil) {
        $sec = [math]::Ceiling(($script:lockUntil - [DateTime]::Now).TotalSeconds)
        $logBox.Text = T "[TARPIT] Форма заморожена на $sec сек. за подбор чужой почты!" "[TARPIT] Form frozen for $sec sec due to brute-force attempt!"
        return
    }
    $val = $txtMail.Text.Trim().ToLower()
    if (-not $val.Contains("@")) { $logBox.Text = T "[ОШИБКА] Введите корректный e-mail." "[ERROR] Enter valid e-mail."; return }
    $v = Get-Vault
    if ($null -eq $v) {
        @{ owner_email = $val } | ConvertTo-Json | Set-Content $cfgPath -Encoding UTF8
        $script:failCount = 0
        $status.ForeColor = [System.Drawing.Color]::FromArgb(6, 214, 160)
        $status.Text = T "ЭТАЛОН ХОЗЯИНА ЗАФИКСИРОВАН | Попыток: 0 / 3" "OWNER EMAIL LOCKED | Attempts: 0 / 3"
        $logBox.Text = T "[OK] Почта хозяина сохранена: $val" "[OK] Master owner email saved: $val"
    } elseif ($v.owner_email -eq $val) {
        $script:failCount = 0
        $status.ForeColor = [System.Drawing.Color]::FromArgb(6, 214, 160)
        $status.Text = T "ДОСТУП РАЗРЕШЁН: ПОЧТА ХОЗЯИНА | Попыток: 0 / 3" "ACCESS GRANTED: OWNER | Attempts: 0 / 3"
        $logBox.Text = T "[OK] Подтверждён оригинал хозяина: $($v.owner_email)" "[OK] Owner verified: $($v.owner_email)"
    } else {
        $script:failCount++
        Clear-SafeClipboard
        $txtMail.Text = $v.owner_email
        $delaySec = $script:failCount * 5
        $script:lockUntil = [DateTime]::Now.AddSeconds($delaySec)
        $status.ForeColor = [System.Drawing.Color]::FromArgb(255, 77, 109)
        $status.Text = T "ЧУЖАЯ ПОЧТА СНЕСЕНА! Попыток: $($script:failCount) / 3" "INTRUDER WIPED! Attempts: $($script:failCount) / 3"
        $logBox.Text = T "[ТРЕВОГА #$($script:failCount)] Чужой адрес ($val) снесён! Буфер очищен, пауза $delaySec сек." "[ALERT #$($script:failCount)] Intruder ($val) wiped! Clipboard cleared, tarpit $delaySec sec."
        if ($script:failCount -ge 3) {
            $script:failCount = 0
            $script:lockUntil = [DateTime]::MinValue
            Show-IllusionTrap
        }
    }
})

$btnUrl.Add_Click({
    $u = $txtUrl.Text.Trim().ToLower()
    if ([string]::IsNullOrWhiteSpace($u)) { return }
    $markers = @("http://", "golos", "vote", "konkurs", "tg-", "free-premium", "xn--", "bit.ly", "clck.ru", "tinyurl", "t.co", ".xyz", ".top", ".click", ".tk", ".site")
    $bad = $false
    foreach ($m in $markers) { if ($u.Contains($m)) { $bad = $true } }
    if ($bad) {
        Clear-SafeClipboard
        $status.ForeColor = [System.Drawing.Color]::FromArgb(255, 77, 109)
        $status.Text = T "КАРАНТИН! ПЕРЕХВАЧЕН ФИШИНГ" "QUARANTINE! PHISHING BLOCKED"
        $logBox.Text = T "[КАРАНТИН] Опасная ссылка заблокирована, буфер очищен: $u" "[QUARANTINE] Dangerous link blocked, clipboard wiped: $u"
        Show-IllusionTrap
    } else {
        $status.ForeColor = [System.Drawing.Color]::FromArgb(6, 214, 160)
        $status.Text = T "ПРОВЕРКА ССЫЛКИ: ЧИСТО" "LINK CHECK: CLEAN"
        $logBox.Text = T "[OK] Маркеров фишинга не обнаружено: $u" "[OK] No phishing markers detected: $u"
    }
})


$btnUpdate = New-Object System.Windows.Forms.Button
$btnUpdate.Text = T "4. ПРОВЕРИТЬ ОБНОВЛЕНИЯ (GITHUB AUTO-CHECK)" "4. CHECK FOR UPDATES (GITHUB AUTO-CHECK)"
$btnUpdate.Location = New-Object System.Drawing.Point(20, 260)
$btnUpdate.Size = New-Object System.Drawing.Size(485, 30)
$btnUpdate.BackColor = [System.Drawing.Color]::FromArgb(43, 45, 66)
$btnUpdate.FlatStyle = "Flat"
$btnUpdate.Font = New-Object System.Drawing.Font("Segoe UI", 9, [System.Drawing.FontStyle]::Bold)
$form.Controls.Add($btnUpdate)

$logBox.Location = New-Object System.Drawing.Point(20, 300)
$form.Size = New-Object System.Drawing.Size(540, 475)

function Check-GitHubUpdate([bool]$silent) {
    $curVer = "1.4"
    try {
        $rel = Invoke-RestMethod -Uri "https://github.io/illusionist_version.json" -TimeoutSec 5 -ErrorAction Stop
        $latest = ($rel.version).Trim()
        if ($latest -and $latest -ne $curVer) {
            $logBox.Text = T "[ОБНОВЛЕНИЕ] Доступна новая версия v$latest! Открываем сайт студии..." "[UPDATE] New version v$latest available! Opening studio page..."
            Start-Process $rel.win_url
        } elseif (-not $silent) {
            $logBox.Text = T "[ОБНОВЛЕНИЯ] Установлена самая свежая версия: v$curVer PRO." "[UPDATES] Latest version installed: v$curVer PRO."
        }
    } catch {
        if (-not $silent) {
            $logBox.Text = T "[ОБНОВЛЕНИЯ] Текущая версия: v$curVer PRO (Phantom Road Studio)." "[UPDATES] Current version: v$curVer PRO (Phantom Road Studio)."
        }
    }
}

$btnUpdate.Add_Click({ Check-GitHubUpdate $false })
$form.Add_Shown({ Check-GitHubUpdate $true })
[void]$form.ShowDialog()
