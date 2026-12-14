# Smart ITCA - Batch 2A test: master-data create/update/delete APIs.
# Backend must be running on port 8080.
# Creates ONLY records with code prefix "ZZ" and deletes them again at the end.
# The one "must be blocked" delete (step 9) is protected twice: by the service
# and by the database foreign keys, so real data cannot be lost.
$base = "http://localhost:8080/api"
$script:pass = 0
$script:fail = 0

# Preflight: never reuse fixture codes/slots from an earlier run or real data.
$existing = @()
try {
    $existing += @((Invoke-RestMethod "$base/classrooms") | Where-Object { $_.roomCode -in @("ZZR1", "ZZR2") })
    $existing += @((Invoke-RestMethod "$base/subjects") | Where-Object { $_.code -eq "ZZSUB1" })
    $existing += @((Invoke-RestMethod "$base/faculty") | Where-Object { $_.employeeCode -eq "ZZFAC1" })
    $existing += @((Invoke-RestMethod "$base/programs") | Where-Object { $_.code -eq "ZZCRUDP" })
    $slots = @(Invoke-RestMethod "$base/time-slots")
    $existing += @($slots | Where-Object { $_.dayOfWeek -eq "SUNDAY" -and $_.periodNumber -in @(11, 12) })
} catch {
    throw "Preflight failed: could not inspect current catalog. No test records were created. $($_.Exception.Message)"
}
if ($existing.Count -gt 0) {
    throw "Preflight stopped: one or more exact CRUD fixture identifiers already exist. Inspect prior test data first."
}

function Call($method, $path, $body = $null) {
    try {
        $params = @{ Method = $method; Uri = "$base$path"; ErrorAction = "Stop" }
        if ($null -ne $body) {
            $params.ContentType = "application/json"
            $params.Body = ($body | ConvertTo-Json -Depth 5)
        }
        $r = Invoke-RestMethod @params
        $code = 200
        if ($method -eq "POST") { $code = 201 }
        if ($method -eq "DELETE") { $code = 204 }
        return @{ code = $code; body = $r }
    } catch {
        $text = ""
        if ($_.ErrorDetails) { $text = $_.ErrorDetails.Message }
        return @{ code = [int]$_.Exception.Response.StatusCode; body = $text }
    }
}

function Check($name, $actual, $expected) {
    if ($actual -eq $expected) {
        Write-Host "PASS  $name (HTTP $actual)" -ForegroundColor Green
        $script:pass++
    } else {
        Write-Host "FAIL  $name (got $actual, expected $expected)" -ForegroundColor Red
        $script:fail++
    }
}

$dept = (Invoke-RestMethod "$base/departments")[0].id
$subjects = Invoke-RestMethod "$base/subjects"

Write-Host "`n--- 1. Classroom ---"
$r = Call POST "/classrooms" @{ roomCode = "ZZR1"; name = "ZZ test room"; roomType = "CLASSROOM"; capacity = 40 }
Check "create classroom" $r.code 201
$roomId = $r.body.id
$r = Call POST "/classrooms" @{ roomCode = "ZZR1"; name = "dup"; roomType = "CLASSROOM"; capacity = 40 }
Check "duplicate room code is refused" $r.code 409
$r = Call POST "/classrooms" @{ roomCode = "ZZR2"; name = "bad"; roomType = "CLASSROOM"; capacity = 0 }
Check "capacity 0 is refused" $r.code 400
$r = Call PUT "/classrooms/$roomId" @{ roomCode = "ZZR1"; name = "ZZ test room"; roomType = "CLASSROOM"; capacity = 55; available = $true }
Check "update classroom" $r.code 200

Write-Host "`n--- 2. Time slot ---"
$r = Call POST "/time-slots" @{ dayOfWeek = "SUNDAY"; periodNumber = 11; startTime = "09:00"; endTime = "09:55"; slotType = "TEACHING" }
Check "create time slot" $r.code 201
$slotId = $r.body.id
$r = Call POST "/time-slots" @{ dayOfWeek = "SUNDAY"; periodNumber = 11; startTime = "10:00"; endTime = "10:55"; slotType = "TEACHING" }
Check "duplicate day+period is refused" $r.code 409
$r = Call POST "/time-slots" @{ dayOfWeek = "SUNDAY"; periodNumber = 12; startTime = "11:00"; endTime = "10:00"; slotType = "TEACHING" }
Check "end before start is refused" $r.code 422

Write-Host "`n--- 3. Subject ---"
$r = Call POST "/subjects" @{ code = "ZZSUB1"; name = "ZZ odd practical"; departmentId = $dept; lectureHours = 3; tutorialHours = 0; practicalHours = 3; subjectType = "THEORY_PRACTICAL" }
Check "odd practical hours are refused" $r.code 422
$r = Call POST "/subjects" @{ code = "ZZSUB1"; name = "ZZ subject"; departmentId = $dept; lectureHours = 3; tutorialHours = 1; practicalHours = 2; subjectType = "THEORY_PRACTICAL"; requiresLab = $true }
Check "create subject" $r.code 201
$subId = $r.body.id

Write-Host "`n--- 4. Faculty + eligibility + availability ---"
$r = Call POST "/faculty" @{ employeeCode = "ZZFAC1"; fullName = "ZZ Test Faculty"; email = "zz@example.test"; designation = "Tester"; departmentId = $dept; maxWeeklyPeriods = 18; active = $true }
Check "create faculty" $r.code 201
$facId = $r.body.id
$ids = @($subjects[0].id, $subId)
$r = Call PUT "/faculty/$facId/subjects" @{ subjectIds = $ids }
Check "set faculty subjects" $r.code 200
Check "faculty has 2 subjects" (@($r.body).Count) 2
$r = Call PUT "/faculty/$facId/availability" @{ timeSlotIds = @($slotId) }
Check "set unavailable slot" $r.code 200
Check "faculty has 1 unavailable slot" (@($r.body).Count) 1
$r = Call PUT "/faculty/$facId/availability" @{ timeSlotIds = @() }
Check "clear unavailable slots" $r.code 200
$r = Call PUT "/faculty/$facId/subjects" @{ subjectIds = @(999999) }
Check "unknown subject id is 404" $r.code 404

Write-Host "`n--- 5. Program + class + class subjects ---"
$r = Call POST "/programs" @{ departmentId = $dept; code = "ZZCRUDP"; name = "ZZ CRUD Program"; durationSemesters = 4 }
Check "create program" $r.code 201
$progId = $r.body.id
$r = Call POST "/classes" @{ programId = $progId; semester = 1; section = "ZZ"; studentStrength = 30; batchCount = 3; homeClassroomId = $roomId }
Check "create class" $r.code 201
$classId = $r.body.id
$r = Call POST "/classes" @{ programId = $progId; semester = 1; section = "ZZ"; studentStrength = 30; batchCount = 3 }
Check "duplicate program+semester+section is refused" $r.code 409
$r = Call PUT "/classes/$classId/subjects" @{ subjectIds = @($subId) }
Check "set class subjects" $r.code 200

Write-Host "`n--- 6. Deletes that must be BLOCKED ---"
$r = Call DELETE "/subjects/$subId"
Check "subject assigned to class/faculty cannot be deleted" $r.code 409
$r = Call DELETE "/classrooms/$roomId"
Check "room that is a class home room cannot be deleted" $r.code 409
$r = Call DELETE "/programs/$progId"
Check "program with classes cannot be deleted" $r.code 409

Write-Host "`n--- 7. Cleanup of the ZZ records ---"
Check "delete class" (Call DELETE "/classes/$classId").code 204
Check "delete program" (Call DELETE "/programs/$progId").code 204
Check "delete faculty" (Call DELETE "/faculty/$facId").code 204
Check "delete subject" (Call DELETE "/subjects/$subId").code 204
Check "delete classroom" (Call DELETE "/classrooms/$roomId").code 204
Check "delete time slot" (Call DELETE "/time-slots/$slotId").code 204
Check "deleted classroom is gone" (Call DELETE "/classrooms/$roomId").code 404

Write-Host "`n--- 8. Real data stays protected (a class that has timetables) ---"
$real = (Invoke-RestMethod "$base/classes")[0].id
$r = Call DELETE "/classes/$real"
Check "class with generated timetables cannot be deleted" $r.code 409

Write-Host "`nPassed: $($script:pass)   Failed: $($script:fail)"
