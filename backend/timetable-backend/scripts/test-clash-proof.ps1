# Smart ITCA - end-to-end clash-proof test through the REAL API and database.
# Backend must be running on port 8080.
#
# It builds a tiny ZZ college that SHARES one theory teacher and one lab teacher
# between two classes, and uses its own academic session "ZZ-TEST", so your real
# 2026-27 ODD timetables are not touched.
#
# !!! AFTER the test run sql\004_cleanup_zz_test_data.sql (see end of output).
# !!! Do not run a "whole college, all classes" generation before that cleanup,
# !!! because the ZZ classes would be included.
$base = "http://localhost:8080/api"
$session = "ZZ-TEST"
$script:pass = 0
$script:fail = 0

# Refuse to reuse fixture identifiers. This prevents the test/cleanup scripts
# from touching any pre-existing college data with the same codes.
$existing = @()
try {
    $existing += @((Invoke-RestMethod "$base/departments") | Where-Object { $_.code -eq "ZZD" })
    $existing += @((Invoke-RestMethod "$base/programs") | Where-Object { $_.code -eq "ZZP" })
    $existing += @((Invoke-RestMethod "$base/faculty") | Where-Object { $_.employeeCode -in @("ZZF1", "ZZF2") })
    $existing += @((Invoke-RestMethod "$base/subjects") | Where-Object { $_.code -in @("ZZT1", "ZZP1") })
    $existing += @((Invoke-RestMethod "$base/classrooms") | Where-Object { $_.roomCode -in @("ZZCR1", "ZZLAB1") })
} catch {
    throw "Preflight failed: could not inspect existing catalog data. No test data was created. $($_.Exception.Message)"
}
if ($existing.Count -gt 0) {
    throw "Preflight stopped: one or more exact ZZ fixture codes already exist. Inspect/clean previous test data before running again. No new data was created."
}

function Call($method, $path, $body = $null) {
    try {
        $params = @{ Method = $method; Uri = "$base$path"; ErrorAction = "Stop" }
        if ($null -ne $body) {
            $params.ContentType = "application/json"
            $params.Body = ($body | ConvertTo-Json -Depth 6)
        }
        $r = Invoke-RestMethod @params
        $code = 200
        if ($method -eq "POST") { $code = 201 }
        if ($method -eq "DELETE") { $code = 204 }
        return @{ code = $code; body = $r }
    } catch {
        $text = ""
        if ($_.ErrorDetails) { $text = $_.ErrorDetails.Message }
        $parsed = $null
        try { $parsed = $text | ConvertFrom-Json } catch { }
        return @{ code = [int]$_.Exception.Response.StatusCode; body = $parsed; text = $text }
    }
}

function Check($name, $condition) {
    if ($condition) {
        Write-Host "PASS  $name" -ForegroundColor Green
        $script:pass++
    } else {
        Write-Host "FAIL  $name" -ForegroundColor Red
        $script:fail++
    }
}

function Gen($mode, $ids, $replace) {
    $b = @{ academicSession = $session; mode = $mode; classIds = @($ids); replaceExisting = $replace }
    return Call POST "/timetables/generate" $b
}

function Sig($entries) {
    return ((@($entries) | ForEach-Object {
        "$($_.dayOfWeek)-$($_.periodNumber)-$($_.subjectCode)-$($_.sessionType)-$($_.batchNo)-$($_.facultyCode)-$($_.classroomCode)"
    } | Sort-Object) -join ";")
}

function NoOverlap($entries) {
    $keys = @($entries | ForEach-Object { "$($_.dayOfWeek)-$($_.periodNumber)" })
    return (@($keys | Sort-Object -Unique).Count -eq $keys.Count)
}

Write-Host "`n--- 0. Build a small ZZ college (2 classes, 1 shared theory teacher, 1 shared lab teacher) ---"
$dept = (Call POST "/departments" @{ code = "ZZD"; name = "ZZ Department" }).body.id
$prog = (Call POST "/programs" @{ departmentId = $dept; code = "ZZP"; name = "ZZ Program"; durationSemesters = 2 }).body.id
Call POST "/classrooms" @{ roomCode = "ZZCR1"; name = "ZZ classroom"; roomType = "CLASSROOM"; capacity = 60 } | Out-Null
Call POST "/classrooms" @{ roomCode = "ZZLAB1"; name = "ZZ lab"; roomType = "LAB"; capacity = 40 } | Out-Null
$classA = (Call POST "/classes" @{ programId = $prog; semester = 1; section = "ZA"; studentStrength = 30; batchCount = 1 }).body.id
$classB = (Call POST "/classes" @{ programId = $prog; semester = 1; section = "ZB"; studentStrength = 30; batchCount = 1 }).body.id
$subT = (Call POST "/subjects" @{ code = "ZZT1"; name = "ZZ theory"; departmentId = $dept; lectureHours = 3; tutorialHours = 0; practicalHours = 0; subjectType = "THEORY" }).body.id
$subP = (Call POST "/subjects" @{ code = "ZZP1"; name = "ZZ practical"; departmentId = $dept; lectureHours = 0; tutorialHours = 0; practicalHours = 2; subjectType = "PRACTICAL"; requiresLab = $true }).body.id
Call PUT "/classes/$classA/subjects" @{ subjectIds = @($subT, $subP) } | Out-Null
Call PUT "/classes/$classB/subjects" @{ subjectIds = @($subT, $subP) } | Out-Null
$f1 = (Call POST "/faculty" @{ employeeCode = "ZZF1"; fullName = "ZZ Theory Teacher"; departmentId = $dept; maxWeeklyPeriods = 18; shortCode = "Z1" }).body.id
$f2 = (Call POST "/faculty" @{ employeeCode = "ZZF2"; fullName = "ZZ Lab Teacher"; departmentId = $dept; maxWeeklyPeriods = 18; shortCode = "Z2" }).body.id
Call PUT "/faculty/$f1/subject-eligibility" @{ items = @(@{ subjectId = $subT; canTeachTheory = $true; canTeachPractical = $false }) } | Out-Null
Call PUT "/faculty/$f2/subject-eligibility" @{ items = @(@{ subjectId = $subP; canTeachTheory = $false; canTeachPractical = $true }) } | Out-Null
Check "ZZ college created" (($dept -gt 0) -and ($classA -gt 0) -and ($classB -gt 0) -and ($f1 -gt 0) -and ($f2 -gt 0))
$allSlots = Invoke-RestMethod "$base/time-slots"

Write-Host "`n--- 1. INDIVIDUAL generation of class A, then class B (global conflict detection) ---"
$r = Gen "INDIVIDUAL" @($classA) $false
Check "class A generated (HTTP 201)" ($r.code -eq 201)
$r = Gen "INDIVIDUAL" @($classB) $false
Check "class B generated (HTTP 201)" ($r.code -eq 201)

$ea = (Call GET "/timetables/class/$classA").body
$eb = (Call GET "/timetables/class/$classB").body
Check "each class has its own timetable (5 periods each)" ((@($ea).Count -eq 5) -and (@($eb).Count -eq 5))

$fac1 = (Call GET "/timetables/faculty/${f1}?session=$session").body
$fac2 = (Call GET "/timetables/faculty/${f2}?session=$session").body
Check "shared theory teacher teaches both classes (6 lectures)" (@($fac1).Count -eq 6)
Check "FACULTY: the shared theory teacher is never in two places at once" (NoOverlap $fac1)
Check "FACULTY: the shared lab teacher is never in two places at once" (NoOverlap $fac2)

$roomKeys = @(@($ea) + @($eb) | ForEach-Object { "$($_.classroomCode)@$($_.dayOfWeek)-$($_.periodNumber)" })
Check "ROOM/LAB: no room or lab used by two classes in the same period" (@($roomKeys | Sort-Object -Unique).Count -eq $roomKeys.Count)

$conf = (Call GET "/timetables/conflicts/active?session=$session").body
Check "college-wide conflict check reports 0 conflicts" (@($conf).Count -eq 0)

Write-Host "`n--- 2. Approved timetables are protected ---"
$sigA = Sig $ea
$sigB = Sig $eb
$r = Gen "INDIVIDUAL" @($classA) $false
Check "regenerating A without replaceExisting is refused (HTTP 409)" ($r.code -eq 409)
Check "A is unchanged after the refusal" ($sigA -eq (Sig (Call GET "/timetables/class/$classA").body))

$r = Call POST "/timetables/generate" @{ academicSession = $session; mode = "INDIVIDUAL"; classIds = @($classA, $classB) }
Check "INDIVIDUAL with two classes is refused (HTTP 422)" ($r.code -eq 422)

Write-Host "`n--- 3. FAILED generation never damages the live timetable ---"
# Force class B to need teacher Z1 in a period where class A already uses Z1.
$busy = @($fac1 | Where-Object { $_.classId -eq $classA })[0]
$busySlot = @($allSlots | Where-Object { $_.dayOfWeek -eq $busy.dayOfWeek -and $_.periodNumber -eq $busy.periodNumber })[0]
$rule = @{ timeSlotId = $busySlot.id; type = "FIXED"; classId = $classB; subjectId = $subT; sessionType = "LECTURE" }
Check "FIXED rule saved" ((Call PUT "/faculty/$f1/availability-rules" @{ rules = @($rule) }).code -eq 200)

$r = Gen "INDIVIDUAL" @($classB) $true
Check "impossible fixed slot makes the generation FAIL (HTTP 422)" ($r.code -eq 422)
Check "failure report says FIXED_SLOT_IMPOSSIBLE" ($r.body.reasonCode -eq "FIXED_SLOT_IMPOSSIBLE")
Check "class B's previous timetable is exactly as before" ($sigB -eq (Sig (Call GET "/timetables/class/$classB").body))
Check "class A's timetable is exactly as before" ($sigA -eq (Sig (Call GET "/timetables/class/$classA").body))
Check "still 0 conflicts after the failed run" (@((Call GET "/timetables/conflicts/active?session=$session").body).Count -eq 0)

Write-Host "`n--- 4. A fixed slot that is FREE is honoured ---"
$usedKeys = @($fac1 | ForEach-Object { "$($_.dayOfWeek)-$($_.periodNumber)" })
$free = @($allSlots | Where-Object { $_.slotType -eq "TEACHING" -and $_.dayOfWeek -eq "TUESDAY" -and ($usedKeys -notcontains "$($_.dayOfWeek)-$($_.periodNumber)") })[0]
$rule2 = @{ timeSlotId = $free.id; type = "FIXED"; classId = $classB; subjectId = $subT; sessionType = "LECTURE" }
Call PUT "/faculty/$f1/availability-rules" @{ rules = @($rule2) } | Out-Null
$r = Gen "INDIVIDUAL" @($classB) $true
Check "class B regenerated with the fixed slot (HTTP 201)" ($r.code -eq 201)
$eb2 = (Call GET "/timetables/class/$classB").body
$hit = @($eb2 | Where-Object { $_.subjectCode -eq "ZZT1" -and $_.facultyCode -eq "ZZF1" -and $_.dayOfWeek -eq $free.dayOfWeek -and $_.periodNumber -eq $free.periodNumber })
Check "FIXED: ZZF1 teaches ZZT1 to class B exactly in the fixed period" (@($hit).Count -eq 1)
Check "class A is still unchanged" ($sigA -eq (Sig (Call GET "/timetables/class/$classA").body))
Check "0 conflicts after the replacement" (@((Call GET "/timetables/conflicts/active?session=$session").body).Count -eq 0)

Write-Host "`n--- 5. WHOLE_COLLEGE generation of both classes together ---"
Call PUT "/faculty/$f1/availability-rules" @{ rules = @() } | Out-Null
$r = Gen "WHOLE_COLLEGE" @($classA, $classB) $true
Check "whole-college generation of both classes (HTTP 201)" ($r.code -eq 201)
$cts = @((Call GET "/timetables/class-timetables?session=$session").body | Where-Object { $_.active })
Check "exactly one ACTIVE timetable per class" ((@($cts | Where-Object { $_.classId -eq $classA }).Count -eq 1) -and (@($cts | Where-Object { $_.classId -eq $classB }).Count -eq 1))
$all = @(@((Call GET "/timetables/class/$classA").body) + @((Call GET "/timetables/class/$classB").body))
Check "still separate timetables, 5 periods each" ((@((Call GET "/timetables/class/$classA").body).Count -eq 5) -and (@((Call GET "/timetables/class/$classB").body).Count -eq 5))
Check "final college-wide check: 0 conflicts" (@((Call GET "/timetables/conflicts/active?session=$session").body).Count -eq 0)

Write-Host "`nPassed: $($script:pass)   Failed: $($script:fail)"
Write-Host "`nNOW RUN sql\004_cleanup_zz_test_data.sql to remove the ZZ test data:" -ForegroundColor Yellow
Write-Host '  Get-Content sql\004_cleanup_zz_test_data.sql | mysql -u root -p college_timetable' -ForegroundColor Yellow
