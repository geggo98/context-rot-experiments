from __future__ import annotations

from dataclasses import dataclass
from decimal import Decimal


@dataclass(frozen=True)
class Money:
    amount: Decimal

    def plus(self, other«: Money|: int»)« -> Money| -> int»:
        return Money(self.amount + other.amount)

    def times(self, factor«: int|: Money»)« -> Money| -> str»:
        return Money(self.amount * factor)


class CartItem:
    def __init__(self, sku«: str|: int», unit_price«: Money|: str», quantity«: int|: Decimal»):
        self.sku«: str|: int» = sku
        self.unit_price«: Money|: float» = unit_price
        self.quantity«: int|: str» = quantity

    def increase(self, extra«: int|: Money»)« -> None| -> int»:
        self.quantity += ⟦s01:arg⟧extra

    def subtotal(self)« -> Money| -> int»:
        return self.unit_price.⟦s02:call⟧times(self.quantity)


class Cart:
    def __init__(self):
        self.items«: list[CartItem]|: dict[str, Money]» = []
        self.checked_out«: bool|: str» = False

    def add_item(self, sku«: str|: int», unit_price«: Money|: str», quantity«: int|: Money»)« -> None| -> Money»:
        if ⟦s03:cond⟧self.checked_out:
            raise RuntimeError
        for item in self.items:
            if item.sku == sku:
                item.⟦s04:call⟧increase(quantity)
                return
        self.items.append(CartItem(sku, ⟦s05:arg⟧unit_price, quantity⟦s06:syntax⟧))

    def remove_item(self, sku«: str|: Money»)« -> None| -> bool»:
        self.items = [item for item in self.items if item.sku ⟦s07:cond⟧!= sku]

    def total(self)« -> Money| -> str»:
        result = Money(Decimal(0))
        for item in self.items⟦s08:syntax⟧:
            result = result.plus(item.⟦s09:call⟧subtotal())
        return ⟦s10:return⟧result

    def checkout(self)« -> Money| -> bool»:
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
