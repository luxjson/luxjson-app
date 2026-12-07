const test = require("node:test");
const assert = require("node:assert/strict");
const { scaleDensityStyle } = require("../lib/density.js");

test("comfortable density preserves the supplied dimensions", () => {
  assert.deepEqual(
    scaleDensityStyle([{ fontSize: 18 }, { paddingHorizontal: 16 }], "comfortable"),
    { fontSize: 18, paddingHorizontal: 16 },
  );
});

test("compact density scales typography and layout spacing", () => {
  assert.deepEqual(
    scaleDensityStyle(
      [{ fontSize: 20, lineHeight: 28 }, { padding: 16, gap: 12, minHeight: 48 }],
      "compact",
    ),
    {
      fontSize: 18,
      lineHeight: 25.2,
      padding: 14.4,
      gap: 10.8,
      minHeight: 43.2,
    },
  );
});

test("compact density scales width, maximum dimensions, and corner radius together", () => {
  assert.deepEqual(
    scaleDensityStyle(
      { width: 40, height: 40, maxWidth: 420, borderRadius: 20 },
      "compact",
    ),
    { width: 36, height: 36, maxWidth: 378, borderRadius: 18 },
  );
});

test("compact density preserves colors, transforms, and non-dimensional values", () => {
  const transform = [{ scale: 0.98 }];
  assert.deepEqual(
    scaleDensityStyle(
      { color: "#fff", opacity: 0.8, transform, borderWidth: 1 },
      "compact",
    ),
    { color: "#fff", opacity: 0.8, transform, borderWidth: 1 },
  );
});

test("unknown density values safely use comfortable dimensions", () => {
  assert.deepEqual(
    scaleDensityStyle({ fontSize: 16, marginBottom: 12 }, "unknown"),
    { fontSize: 16, marginBottom: 12 },
  );
});
