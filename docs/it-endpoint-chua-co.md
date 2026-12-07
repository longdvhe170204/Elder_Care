# Endpoint chưa có test nhắc tới (heuristic)

Quét 2026-12-07: lấy đoạn cuối của đường dẫn mỗi endpoint trong `*Controller.java`, nếu không xuất hiện trong bất kỳ file test nào thì coi là chưa có test. Phép thử lỏng: số thật có thể nhiều hơn.

## administration (9/65)

- `Post /api/v1/accounts/{}/remove-role`
- `Post /api/v1/auth/change-password`
- `Get /api/v1/early-unlock-candidates`
- `Post /api/v1/roles/{}/restore-permission`
- `Post /api/v1/accounts/{}/restore-permission`
- `Get /api/v1/professional-activities`
- `Post /api/v1/professional-activities`
- `Put /api/v1/professional-activities/{}`
- `Post /api/v1/approval-requests/{}/edit-content`

## admission (12/78)

- `Post /api/v1/absences/{}/extend-expected-return`
- `Post /api/v1/admission-applications/{}/admission-opinion`
- `Get /api/v1/contracts/{}/non-standard-terms`
- `Post /api/v1/contracts/{}/submit-terms-for-approval`
- `Post /api/v1/day-care-absence-notices`
- `Get /api/v1/day-care-closure-days`
- `Post /api/v1/day-care-closure-days`
- `Get /api/v1/residents/{}/death-record`
- `Post /api/v1/residents/{}/post-death-tasks/request-settlement-exception`
- `Get /api/v1/services/{}/mismatched-price-contracts`
- `Post /api/v1/waiting-list-entries/{}/cancel-waiting`
- `Post /api/v1/waiting-list-entries/{}/confirm-still-needed`

## belongings (6/35)

- `Get /api/v1/belongings/condition-levels`
- `Post /api/v1/belongings/condition-levels`
- `Get /api/v1/belongings/storage-locations`
- `Post /api/v1/belongings/storage-locations`
- `Post /api/v1/belongings/handovers/{}/link-incident`
- `Get /api/v1/staff/{}/held-belongings`

## billing (10/69)

- `Get /api/v1/payment-notices/pending-issue`
- `Get /api/v1/costs/post-finalization-changes`
- `Post /api/v1/costs/statements/{}/submit-for-finalization`
- `Post /api/v1/costs/statements/batch-submit-for-finalization`
- `Post /api/v1/costs/statements/batch-finalize`
- `Get /api/v1/procurement-medication-lines`
- `Get /api/v1/purchase-assistance-requests`
- `Post /api/v1/purchase-assistance-requests`
- `Post /api/v1/purchase-assistance-requests/{}/request-additional-consent`
- `Post /api/v1/purchase-assistance-requests/{}/withdraw-additional-consent`

## care (5/86)

- `Get /api/v1/result-values`
- `Post /api/v1/result-values`
- `Put /api/v1/result-values/{}`
- `Get /api/v1/residents/{}/care-plan-linked-schedule`
- `Post /api/v1/trips/{}/eligibility-assessments`

## common (0/2)


## family (3/48)

- `Get /api/v1/feedback/{}/assignable-staff`
- `Get /api/v1/family-portal/residents/{}/daily-care-schedule`
- `Get /api/v1/resident-channel/daily-care-schedule`

## health (4/23)

- `Get /api/v1/residents/{}/measurement-schedules`
- `Post /api/v1/residents/{}/measurement-schedules`
- `Get /api/v1/measurement-schedules/{}/measurement-times`
- `Get /api/v1/vital-signs/missing-personal-threshold`

## incident (25/82)

- `Post /api/v1/alerts/{}/mark-arrived`
- `Post /api/v1/alerts/{}/follow-ups`
- `Post /api/v1/alerts/{}/activate-emergency`
- `Post /api/v1/isolations`
- `Get /api/v1/isolations`
- `Post /api/v1/isolations/{}/attach-incident`
- `Get /api/v1/alerts/{}/call-115-info`
- `Get /api/v1/incidents/{}/call-115-info`
- `Get /api/v1/incidents/{}/emergency-card`
- `Get /api/v1/residents/{}/handover-staff`
- `Get /api/v1/transfer-summaries/{}`
- `Post /api/v1/transfer-summaries/{}/reprint`
- `Get /api/v1/trend-rules`
- `Put /api/v1/trend-rules/{}`
- `Get /api/v1/incident-types`
- `Post /api/v1/incident-types`
- `Put /api/v1/incident-types/{}`
- `Get /api/v1/progression-types`
- `Post /api/v1/progression-types`
- `Get /api/v1/incidents/{}/family-notice`
- `Post /api/v1/incidents/{}/family-notice`
- `Get /api/v1/incident-floors`
- `Get /api/v1/incidents/{}/follow-up-tasks`
- `Get /api/v1/incident-residents`
- `Get /api/v1/family-portal/sos-outside/{}`

## medication (30/65)

- `Get /api/v1/dose-reviews`
- `Get /api/v1/residents/{}/family-medications`
- `Post /api/v1/residents/{}/family-medications`
- `Get /api/v1/family-medications/{}`
- `Post /api/v1/family-medications/{}/confirm-use`
- `Post /api/v1/family-medications/{}/hold-only`
- `Post /api/v1/family-medications/{}/stop-use`
- `Post /api/v1/family-medications/{}/mark-depleted`
- `Post /api/v1/family-medications/{}/notify-running-low`
- `Get /api/v1/residents/{}/medications-to-bring`
- `Get /api/v1/residents/{}/medication-handovers`
- `Post /api/v1/residents/{}/medication-handovers`
- `Post /api/v1/residents/{}/no-medication-orders`
- `Get /api/v1/residents/{}/medication-reconciliations`
- `Get /api/v1/medication-reconciliation-worklist`
- `Post /api/v1/residents/{}/medication-reconciliations`
- `Get /api/v1/medication-reconciliations/{}`
- `Post /api/v1/medication-reconciliations/{}/propose-correction`
- `Get /api/v1/residents/{}/medication-schedule`
- `Get /api/v1/medication-doses/{}`
- `Patch /api/v1/prescriptions/{}/instruction-note`
- `Post /api/v1/prescriptions/{}/resume-temporarily`
- `Post /api/v1/prescriptions/{}/change-dosage`
- `Get /api/v1/prescriptions/{}/prn-administrations`
- `Post /api/v1/prescriptions/{}/prn-administrations/{}/effectiveness`
- `Post /api/v1/prescriptions/{}/prn-administrations`
- `Post /api/v1/supplied-medication-intakes`
- `Get /api/v1/supplied-medication-intakes`
- `Post /api/v1/floors/{}/temporary-nurses`
- `Get /api/v1/floors/{}/temporary-nurses`

## notification (4/16)

- `Get /api/v1/direct-contacts`
- `Post /api/v1/push-devices`
- `Get /api/v1/notification-history`
- `Get /api/v1/delivery-errors`

## nutrition (2/46)

- `Post /api/v1/nutrition/food-ingredients`
- `Post /api/v1/daily-meals/{}/extra-portions`

## reporting (0/6)


## resident (23/53)

- `Post /api/v1/assessments/{}/discard-draft`
- `Get /api/v1/residents/{}/care-level-history`
- `Post /api/v1/residents/{}/care-level-change-decisions`
- `Get /api/v1/residents/{}/care-level-change-decisions`
- `Get /api/v1/residents/{}/end-of-life-wishes`
- `Post /api/v1/residents/{}/end-of-life-wishes`
- `Get /api/v1/residents/{}/initial-health-record`
- `Put /api/v1/residents/{}/initial-health-record`
- `Get /api/v1/residents/{}/health-items`
- `Post /api/v1/residents/{}/health-items`
- `Post /api/v1/residents/{}/update-personal-info`
- `Get /api/v1/residents/{}/linked-profiles`
- `Get /api/v1/residents/{}/status-history`
- `Post /api/v1/residents/{}/complete-admission`
- `Post /api/v1/residents/{}/cancel-admission`
- `Post /api/v1/residents/{}/grant-temporary-absence`
- `Post /api/v1/residents/{}/record-return`
- `Post /api/v1/residents/{}/end-residency`
- `Post /api/v1/residents/{}/record-death`
- `Get /api/v1/residents/{}/treatment-wishes`
- `Post /api/v1/residents/{}/treatment-wishes`
- `Get /api/v1/residents/{}/end-of-life-wish-draft`
- `Get /api/v1/residents/{}/treatment-wish-draft`

## roombedallocation (16/85)

- `Get /api/v1/bed-allocations/suitable-beds`
- `Get /api/v1/beds/{}/state-history`
- `Get /api/v1/bed-transfer-reasons`
- `Post /api/v1/bed-transfer-reasons`
- `Put /api/v1/bed-transfer-reasons/{}`
- `Get /api/v1/bed-transfer-reasons/{}`
- `Delete /api/v1/bed-transfer-reasons/{}`
- `Post /api/v1/bed-allocations/{}/confirm-isolated-stay`
- `Get /api/v1/day-care-rest-areas/registration-counts`
- `Get /api/v1/bed-allocations/prescribing-doctors`
- `Get /api/v1/room-isolation/pending-stays`
- `Get /api/v1/room-types`
- `Post /api/v1/room-types`
- `Put /api/v1/room-types/{}`
- `Get /api/v1/room-types/{}`
- `Delete /api/v1/room-types/{}`

## staffing (23/81)

- `Post /api/v1/assignments/{}/draft-update-preview`
- `Post /api/v1/assignments/{}/update-draft`
- `Get /api/v1/floor-manager-assignments`
- `Post /api/v1/floor-manager-assignments`
- `Post /api/v1/shifts/{}/copy-assignments`
- `Get /api/v1/shifts/{}/assignment-resolution`
- `Get /api/v1/shifts/{}/unassigned-residents`
- `Get /api/v1/credential-types`
- `Post /api/v1/credential-types`
- `Get /api/v1/practice-scopes`
- `Get /api/v1/handovers/{}/source-records`
- `Post /api/v1/handovers/{}/supplement-and-resubmit`
- `Post /api/v1/shifts/{}/personal-handover`
- `Delete /api/v1/shifts/{}/personal-handover`
- `Get /api/v1/personal-handovers`
- `Post /api/v1/shifts/{}/add-staff`
- `Post /api/v1/shifts/{}/change-lead`
- `Get /api/v1/duty-basis-audit-logs`
- `Get /api/v1/shifts/{}/staffing-ratios`
- `Get /api/v1/shift-schedules/{}/publication-preview`
- `Get /api/v1/on-duty-doctors`
- `Post /api/v1/staff/{}/terminate-employment`
- `Get /api/v1/shift-swaps/recipient-shifts`

