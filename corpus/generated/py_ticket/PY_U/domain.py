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
    def __init__(self, name, capacity):
        self.name = name
        self.capacity = capacity
        self.assigned = []

    def has_capacity(self):
        return len(self.assigned) < self.capacity

    def take(self, ticket):
        self.assigned.append(ticket)

    def release(self, ticket):
        self.assigned.remove(ticket)


class Ticket:
    def __init__(self, title, priority):
        self.title = title
        self.priority = priority
        self.status = Status.OPEN
        self.assignee = None
        self.notes = []

    def assign_to(self, agent):
        if self.status is Status.RESOLVED:
            raise RuntimeError
        if not agent.has_capacity():
            raise RuntimeError
        agent.take(self)
        self.assignee = agent
        self.status = Status.IN_PROGRESS

    def add_note(self, author, body):
        self.notes.append(Note(author, body))

    def resolve(self):
        if self.assignee is None:
            raise RuntimeError
        self.assignee.release(self)
        self.assignee = None
        self.status = Status.RESOLVED

    def is_resolved(self):
        return self.status is Status.RESOLVED


class TicketQueue:
    def __init__(self):
        self.tickets = []

    def submit(self, ticket):
        self.tickets.append(ticket)

    def next_open(self):
        candidates = [ticket for ticket in self.tickets if ticket.status is Status.OPEN]
        if not candidates:
            return None
        return max(candidates, key=lambda ticket: ticket.priority)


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
