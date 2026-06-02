import json
import sys
from pathlib import Path

KING = {
    (-1,  1): "0",
    (0,  1): "1",
    (1,  1): "2",
    (1,  0): "3",
    (1, -1): "4",
    (0, -1): "5",
    (-1, -1): "6",
    (-1,  0): "7",
}

KNIGHT = {
    (-1,  2): "8",
    (1,  2): "9",
    (2,  1): "a",
    (2, -1): "b",
    (1, -2): "c",
    (-1, -2): "d",
    (-2, -1): "e",
    (-2,  1): "f",
}

MOVE_TO_HEX = {**KING, **KNIGHT}


def decode_comment_path(points):
    if not points or len(points) < 2:
        return ""

    hex_chars = []
    for (x1, y1), (x2, y2) in zip(points, points[1:]):
        dx = x2 - x1
        dy = y2 - y1

        step = MOVE_TO_HEX.get((dx, dy))
        if step is None:
            raise ValueError(f"Неизвестный шаг: {(dx, dy)} между {
                             (x1, y1)} -> {(x2, y2)}")

        hex_chars.append(step)

    return "".join(hex_chars)


def main():
    if len(sys.argv) < 2:
        print("Usage: python parse_comment.py input.json")
        sys.exit(1)

    data = json.loads(Path(sys.argv[1]).read_text(encoding="utf-8"))

    comments = data["comments"]

    for i, path in enumerate(comments):
        decoded = decode_comment_path(path)
        print(f"comment[{i}]: {decoded}")


if __name__ == "__main__":
    main()
