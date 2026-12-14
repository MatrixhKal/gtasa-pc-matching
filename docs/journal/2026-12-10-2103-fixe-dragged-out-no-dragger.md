# 2026-12-10: the dragged-out-of-car response with no dragger no longer reads through null (fixE, #4427)

**Done.** In `CEventHandler::ComputeDraggedOutCarResponse`, the kill response's `else` (no dragging ped) first turned
the ped to face the dragger, reading `pDraggingPed`'s position through the null pointer. That turn is dropped. The ped
shakes its fist where it stands, and the rest of the branch is PC's (bugInv's row 7). This is hardening: zsrv approved it
although the stock game can't reach it.

**Decided.** Android has the same code, so there is no Android form to copy. Dropping the turn is the smallest change
that keeps every other task of the branch: the fist or the pause, the jacked-on-street line where the other branch has
it, and the steal-back (driver) or drag-and-enter (passenger). `CTaskComplexDragPedFromCar` already takes a null target:
its `CreateFirstSubTask` gives no sub task. So the old comment ("both of its uses read through it") was half wrong. Facing
the car instead would invent behaviour that no code shows.

**Learned.** `CEventDraggedOutCar::AffectsPed` is false once the dragging ped is gone. `CEventGroup::Add` and
`GetHighestPriorityEvent` both test it, so the stock game never handles such an event (fixC). Scratch run: the event
stays unhandled after the dragger is deleted, and is handled the next frame when he isn't. In the 119-mission run the
response never ran without a dragger. Computing the response directly for an event with no dragger crashed the before
build (SIGSEGV in `ComputeDraggedOutCarResponse`) as driver and as passenger. With the fix, 8 tries of each ran clean.
Given to the ped, the response played through: out of the car, fist, back in.

**Checked.** The scratch runs above, and the 119 missions from fpsF's save (exact 30 fps, `GTASA_SCENE_REPEATABLE`, 75 s
each) with and without fixE's four fixes. 119 of 119 had the same trajectories and world hashes. The i386 Linux port
builds.
