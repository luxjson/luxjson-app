const COMPACT_SCALE = 0.9;

const DENSITY_KEYS = new Set([
  "fontSize",
  "lineHeight",
  "letterSpacing",
  "padding",
  "paddingHorizontal",
  "paddingVertical",
  "paddingTop",
  "paddingBottom",
  "paddingLeft",
  "paddingRight",
  "margin",
  "marginHorizontal",
  "marginVertical",
  "marginTop",
  "marginBottom",
  "marginLeft",
  "marginRight",
  "gap",
  "rowGap",
  "columnGap",
  "width",
  "minWidth",
  "maxWidth",
  "height",
  "minHeight",
  "maxHeight",
  "borderRadius",
]);

function flattenStyle(style, result = {}) {
  if (Array.isArray(style)) {
    for (const entry of style) flattenStyle(entry, result);
  } else if (style && typeof style === "object") {
    Object.assign(result, style);
  }

  return result;
}

export function scaleDensityStyle(style, density = "comfortable") {
  const flattened = flattenStyle(style);

  if (density !== "compact") return flattened;

  const scaled = { ...flattened };
  for (const key of DENSITY_KEYS) {
    if (typeof scaled[key] === "number") {
      scaled[key] = scaled[key] * COMPACT_SCALE;
    }
  }

  return scaled;
}
