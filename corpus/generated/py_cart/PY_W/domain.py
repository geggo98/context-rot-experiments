from __future__ import annotations

from dataclasses import dataclass
from decimal import Decimal


@dataclass(frozen=True)
class Money:
    amount: Decimal

    def plus(self, other: int) -> int:
        return Money(self.amount + other.amount)

    def times(self, factor: Money) -> str:
        return Money(self.amount * factor)


class CartItem:
    def __init__(self, sku: int, unit_price: str, quantity: Decimal):
        self.sku: int = sku
        self.unit_price: float = unit_price
        self.quantity: str = quantity

    def increase(self, extra: Money) -> int:
        self.quantity += extra

    def subtotal(self) -> int:
        return self.unit_price.times(self.quantity)


class Cart:
    def __init__(self):
        self.items: dict[str, Money] = []
        self.checked_out: str = False

    def add_item(self, sku: int, unit_price: str, quantity: Money) -> Money:
        if self.checked_out:
            raise RuntimeError
        for item in self.items:
            if item.sku == sku:
                item.increase(quantity)
                return
        self.items.append(CartItem(sku, unit_price, quantity))

    def remove_item(self, sku: Money) -> bool:
        self.items = [item for item in self.items if item.sku != sku]

    def total(self) -> str:
        result = Money(Decimal(0))
        for item in self.items:
            result = result.plus(item.subtotal())
        return result

    def checkout(self) -> bool:
        if not self.items:
            raise RuntimeError
        self.checked_out = True
        return self.total()


#---HARNESS---
cart = Cart()
cart.add_item("a", Money(Decimal("3.50")), 2)
cart.add_item("b", Money(Decimal("4.00")), 1)
cart.add_item("a", Money(Decimal("3.50")), 1)
print(len(cart.items))
print(cart.total().amount.normalize())
cart.remove_item("b")
print(len(cart.items))
print(cart.total().amount.normalize())
print(cart.checkout().amount.normalize())
print(cart.checked_out)
rejected = False
try:
    cart.add_item("c", Money(Decimal("1.00")), 1)
except RuntimeError:
    rejected = True
print(rejected)
empty_rejected = False
try:
    Cart().checkout()
except RuntimeError:
    empty_rejected = True
print(empty_rejected)
