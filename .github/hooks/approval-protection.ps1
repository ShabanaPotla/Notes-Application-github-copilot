$ErrorActionPreference = "Stop"

try {
    $inputJson = [Console]::In.ReadToEnd()
    $data = $inputJson | ConvertFrom-Json
    $toolName = [string]$data.tool_name
    $toolArgs = $data.tool_input

    $filePath = $toolArgs.filePath
    if (-not $filePath) { $filePath = $toolArgs.path }
    $command = [string]$toolArgs.command

    $root = (Resolve-Path (Join-Path $PSScriptRoot "../..")).Path
    $statePath = Join-Path $root "docs/approval-state.json"

    $state = @{
        gate1Approved = $false
        gate2Approved = $false
        gate3Approved = $false
    }

    if (Test-Path $statePath) {
        $loaded = Get-Content $statePath -Raw | ConvertFrom-Json
        if ($null -ne $loaded.gate1Approved) { $state.gate1Approved = [bool]$loaded.gate1Approved }
        if ($null -ne $loaded.gate2Approved) { $state.gate2Approved = [bool]$loaded.gate2Approved }
        if ($null -ne $loaded.gate3Approved) { $state.gate3Approved = [bool]$loaded.gate3Approved }
    }

    $normalizedFile = ""
    if ($filePath) {
        $normalizedFile = $filePath.Replace('\', '/')
    }

    if ($normalizedFile -match 'notes_application_claude|notes_application_claude_agents') {
        @{"permissionDecision"="deny"; "permissionDecisionReason"="Claude reference folders are read-only."} |
            ConvertTo-Json -Compress
        exit 0
    }

    if ($normalizedFile -match '(^|/)src/main/java/|(^|/)src/test/java/') {
        if (-not $state.gate2Approved) {
            @{"permissionDecision"="deny"; "permissionDecisionReason"="Implementation requires Gate 2 approval."} |
                ConvertTo-Json -Compress
            exit 0
        }
    }

    if ($normalizedFile -match '(^|/)docs/(requirements|architecture|design-review|implementation-plan|review|verification|pr-preparation)\.md$') {
        $protected = (
            ($normalizedFile -match 'requirements\.md$' -and $state.gate1Approved) -or
            ($normalizedFile -match 'implementation-plan\.md$' -and $state.gate2Approved)
        )

        if ($protected) {
            @{"permissionDecision"="deny"; "permissionDecisionReason"="Approved SDLC artifacts require explicit re-authorization."} |
                ConvertTo-Json -Compress
            exit 0
        }
    }

    if ($command -and $command -match '(git\s+(commit|push)|gh\s+pr\s+(create|merge)|git\s+commit)') {
        if (-not $state.gate3Approved) {
            @{"permissionDecision"="deny"; "permissionDecisionReason"="Commit, push, merge, or PR creation requires Gate 3 approval."} |
                ConvertTo-Json -Compress
            exit 0
        }
    }

    Write-Output '{}'
    exit 0
}
catch {
    [Console]::Error.WriteLine("Approval protection hook failed: $($_.Exception.Message)")
    exit 1
}