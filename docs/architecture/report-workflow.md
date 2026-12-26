# Report and proposal lifecycle

Reports start as `PUBLISHED`, with community voting open. Administrators
moderate content and review reports above the voting threshold under
[ADR 1](adrs/0001-system-roles.md). The space manager decides whether
to open the location for proposals and which proposal to authorize.

| Event | Report after event | Affected proposal after event |
|---|---|---|
| Manager opens the location | OPEN_FOR_PROPOSALS | — |
| Report rejected while published or open | REJECTED | — |
| Citizen submits an idea | OPEN_FOR_PROPOSALS | PENDING |
| Idea rejected or withdrawn | OPEN_FOR_PROPOSALS | REJECTED or WITHDRAWN |
| Manager selects an idea | AWAITING_REALIZATION | ACCEPTED |
| Selected artist withdraws | OPEN_FOR_PROPOSALS | WITHDRAWN |
| Artist submits completion photos | AWAITING_VERIFICATION | AWAITING_VERIFICATION |
| Corrections requested | AWAITING_REALIZATION | ACCEPTED |
| Work verified | COMPLETED | COMPLETED |

V2 validates status transitions on updates and limits each report to one
selected proposal, including verification and completion. A rejected
decision requires a reason. Approval decisions use `APPROVED` even though
the selected proposal uses `ACCEPTED`.

Each proposal can have multiple photos of each type in `proposal_photos`.
Use `VISUALIZATION` for design images and `COMPLETION` for evidence of
finished work. Only completion photos count toward verification.

The API must check permissions, use the initial status defaults, check for
completion photos and update both records, decisions and audit entries
in one transaction. Changing a proposal alone does not update its report.
