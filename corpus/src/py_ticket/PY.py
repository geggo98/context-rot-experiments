from __future__ import annotations

from dataclasses import dataclass
from enum import Enum
from typing import Optional


class Status(Enum):
    OPEN = 1
    IN_PROGRESS = 2
    RESOLVED = 3


@dataclass(frozen=True)
class Note:
    author: str
    body: str


class Agent:
    def __init__(self, name«: str|: int», capacity«: int|: str»):
        self.name«: str|: int» = name
        self.capacity«: int|: str» = capacity
        self.assigned«: list[Ticket]|: dict[str, Note]» = []

    def has_capacity(self)« -> bool| -> int»:
        return len(self.assigned) ⟦s01:cond⟧< self.capacity

    def take(self, ticket«: Ticket|: str»)« -> None| -> bool»:
        self.assigned.append(⟦s02:arg⟧ticket)

    def release(self, ticket«: Ticket|: int»)« -> None| -> Note»:
        self.assigned.remove(ticket)


class Ticket:
    def __init__(self, title«: str|: Agent», priority«: int|: str»):
        self.title«: str|: int» = title
        self.priority«: int|: str» = priority
        self.status«: Status|: bool» = Status.OPEN
        self.assignee«: Optional[Agent]|: Optional[str]» = None
        self.notes«: list[Note]|: dict[str, int]» = []

    def assign_to(self, agent«: Agent|: str»)« -> None| -> Agent»:
        if self.status is Status.RESOLVED:
            raise RuntimeError
        if not agent.⟦s03:call⟧has_capacity():
            raise RuntimeError
        agent.⟦s04:call⟧take(self)
        self.assignee = agent
        self.status = Status.IN_PROGRESS

    def add_note(self, author«: str|: Agent», body«: str|: Note»)« -> None| -> Note»:
        self.notes.append(Note(author, ⟦s05:arg⟧body⟦s06:syntax⟧))

    def resolve(self)« -> None| -> bool»:
        if ⟦s07:cond⟧self.assignee is None:
            raise RuntimeError
        self.assignee.⟦s08:call⟧release(self)
        self.assignee = None
        self.status = Status.RESOLVED

    def is_resolved(self)« -> bool| -> Status»:
        return self.status is Status.RESOLVED


class TicketQueue:
    def __init__(self):
        self.tickets«: list[Ticket]|: dict[int, Agent]» = []

    def submit(self, ticket«: Ticket|: int»)« -> None| -> Ticket»:
        self.tickets.append(ticket)

    def next_open(self)« -> Optional[Ticket]| -> int»:
        candidates = [ticket for ticket in self.tickets if ticket.status is Status.OPEN]
        if not candidates:
            return None
        return ⟦s09:return⟧max(candidates, key=lambda ticket⟦s10:syntax⟧: ticket.priority)


#---HARNESS---
queue = TicketQueue()
minor = Ticket("a", 1)
major = Ticket("b", 5)
third = Ticket("c", 3)
queue.submit(minor)
queue.submit(major)
queue.submit(third)
print(queue.next_open().priority)
agent = Agent("x", 1)
print(agent.has_capacity())
major.assign_to(agent)
print(agent.has_capacity())
print(queue.next_open().priority)
rejected = False
try:
    third.assign_to(agent)
except RuntimeError:
    rejected = True
print(rejected)
major.add_note("x", "y")
print(len(major.notes))
major.resolve()
print(major.is_resolved())
print(len(agent.assigned))
unassigned_rejected = False
try:
    minor.resolve()
except RuntimeError:
    unassigned_rejected = True
print(unassigned_rejected)
resolved_rejected = False
try:
    major.assign_to(agent)
except RuntimeError:
    resolved_rejected = True
print(resolved_rejected)
third.assign_to(agent)
minor.assign_to(Agent("z", 2))
print(queue.next_open() is None)
