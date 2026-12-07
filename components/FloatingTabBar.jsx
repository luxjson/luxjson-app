import { Dimensions, Platform, Pressable, StyleSheet, Text, View } from "react-native";
import { useSafeAreaInsets } from "react-native-safe-area-context";
import { useTheme } from "../context/ThemeContext";
import { scaleDensityStyle } from "../lib/density";

const SCREEN_WIDTH = Dimensions.get("window").width;
const FLOATING_MARGIN = Platform.OS === "web" ? 32 : 16;

export default function FloatingTabBar({ state, descriptors, navigation }) {
  const { theme, navStyle, density } = useTheme();
  const insets = useSafeAreaInsets();
  const floating = navStyle === "floating";
  const compact = density === "compact";
  const densityScale = compact ? 0.9 : 1;
  const floatingWidth = Math.min(SCREEN_WIDTH - FLOATING_MARGIN * 2, 320);

  const tabs = state.routes.map((route, index) => {
    const { options } = descriptors[route.key];
    const isFocused = state.index === index;
    const label = options.tabBarLabel ?? options.title ?? route.name;
    const color = isFocused ? theme.primary : theme.onSurfaceVariant;

    const onPress = () => {
      const event = navigation.emit({
        type: "tabPress",
        target: route.key,
        canPreventDefault: true,
      });

      if (!isFocused && !event.defaultPrevented) {
        navigation.navigate(route.name);
      }
    };

    return (
      <Pressable
        key={route.key}
        onPress={onPress}
        accessibilityRole="tab"
        accessibilityState={{ selected: isFocused }}
        accessibilityLabel={options.tabBarAccessibilityLabel ?? String(label)}
        style={({ pressed }) => [
          scaleDensityStyle(styles.tab, density),
          pressed && styles.tabPressed,
        ]}
      >
        {options.tabBarIcon?.({
          focused: isFocused,
          color,
          size: (floating ? 28 : 24) * densityScale,
        })}

        {!floating && (
          <Text
            numberOfLines={1}
            style={[
              scaleDensityStyle(styles.label, density),
              { color, fontFamily: "LuxFirsNeue" },
            ]}
          >
            {label}
          </Text>
        )}
      </Pressable>
    );
  });

  if (!floating) {
    return (
      <View style={styles.classicWrapper}>
        <View
          style={[
            styles.bar,
            {
              backgroundColor: theme.surface,
              borderColor: theme.surfaceVariant,
              width: "100%",
              height: 72 * densityScale + insets.bottom,
              paddingBottom: insets.bottom,
              borderTopWidth: 1,
            },
          ]}
        >
          {tabs}
        </View>
      </View>
    );
  }

  return (
    <View pointerEvents="box-none" style={styles.floatingWrapper}>
      <View
        style={[
          styles.shadowLayer,
          {
            width: floatingWidth,
            borderRadius: 1000,
            borderWidth: 1,
            borderColor: theme.surfaceVariant,
            backgroundColor: theme.surface,
            marginBottom:
              Platform.OS === "web"
                ? 16 * densityScale
                : Math.max(insets.bottom + 8 * densityScale, 20 * densityScale),
          },
        ]}
      >
        <View
          style={[
            scaleDensityStyle(styles.bar, density),
            {
              backgroundColor: theme.surface,
              borderColor: theme.surfaceVariant,
              height: 68 * densityScale,
              borderRadius: 34 * densityScale,
              borderWidth: 1,
            },
          ]}
        >
          {tabs}
        </View>
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  floatingWrapper: {
    position: "absolute",
    left: 0,
    right: 0,
    bottom: 10,
    alignItems: "center",
    zIndex: 10,
  },
  classicWrapper: {
    width: "100%",
  },
  shadowLayer: {},
  bar: {
    flexDirection: "row",
    alignItems: "center",
    overflow: "hidden",
  },
  tab: {
    flex: 1,
    height: "100%",
    alignItems: "center",
    justifyContent: "center",
    gap: 2,
  },
  tabPressed: {
    opacity: 0.7,
  },
  label: {
    fontSize: 10,
  },
});
