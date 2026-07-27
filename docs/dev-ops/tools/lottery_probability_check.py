#!/usr/bin/env python3
import random
from collections import Counter

AWARDS = [
    ("10积分", 7000),
    ("95折券", 1200),
    ("满50减5元券", 1000),
    ("立减5元券", 700),
    ("100元内免单券", 100),
]


def draw_once(total_weight: int) -> str:
    pick = random.randrange(total_weight)
    current = 0
    for name, weight in AWARDS:
        current += weight
        if pick < current:
            return name
    return AWARDS[-1][0]


def main():
    total_weight = sum(weight for _, weight in AWARDS)
    times = 100000
    result = Counter(draw_once(total_weight) for _ in range(times))
    print(f"simulate_times={times}")
    for name, weight in AWARDS:
        expect = weight / total_weight * 100
        actual = result[name] / times * 100
        print(f"{name:>12} expect={expect:>6.2f}% actual={actual:>6.2f}% count={result[name]}")


if __name__ == "__main__":
    main()
