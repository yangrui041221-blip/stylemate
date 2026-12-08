import type {
  GarmentCategory,
  GarmentPattern,
  Locale,
  Occasion,
  Season
} from "@/lib/domain";

export const colorOptions = [
  { value: "Black", hex: "#1c1c1a", en: "Black" },
  { value: "White", hex: "#f8f4ec", en: "White" },
  { value: "Blue", hex: "#6e90b8", en: "Blue" },
  { value: "Navy", hex: "#2f4667", en: "Navy" },
  { value: "Cream", hex: "#ede0cd", en: "Cream" },
  { value: "Sand", hex: "#ccb08d", en: "Sand" },
  { value: "Sage", hex: "#8ba38f", en: "Sage" },
  { value: "Green", hex: "#4a8c5c", en: "Green" },
  { value: "Indigo", hex: "#44557d", en: "Indigo" },
  { value: "Rose", hex: "#cf9ea6", en: "Rose" },
  { value: "Red", hex: "#b83a3a", en: "Red" },
  { value: "Burgundy", hex: "#7a2b3d", en: "Burgundy" },
  { value: "Silver", hex: "#b8b8bf", en: "Silver" },
  { value: "Charcoal", hex: "#50525a", en: "Charcoal" },
  { value: "Olive", hex: "#6d7453", en: "Olive" },
  { value: "Camel", hex: "#b78c62", en: "Camel" },
  { value: "Brown", hex: "#6b4226", en: "Brown" },
  { value: "Beige", hex: "#c8b99a", en: "Beige" }
] as const;

const categoryLabels: Record<GarmentCategory, string> = {
  TOP: "Tops",
  BOTTOM: "Bottoms",
  OUTERWEAR: "Outerwear",
  DRESS: "Dresses",
  SHOES: "Shoes",
  ACCESSORY: "Accessories"
};

const patternLabels: Record<GarmentPattern, string> = {
  SOLID: "Solid",
  STRIPED: "Striped",
  CHECKED: "Checked",
  PRINTED: "Printed",
  TEXTURED: "Textured"
};

const seasonLabels: Record<Season, string> = {
  SPRING: "Spring",
  SUMMER: "Summer",
  AUTUMN: "Autumn",
  WINTER: "Winter"
};

const occasionLabels: Record<Occasion, string> = {
  COMMUTE: "Commute",
  DATE: "Date",
  WEEKEND: "Weekend",
  SPORT: "Sport",
  PARTY: "Party",
  TRAVEL: "Travel",
  EVERYDAY: "Everyday"
};

const englishCopy = {
  brand: {
    title: "STYLEMATE",
    subtitle: "AI Styling Companion"
  },
  nav: {
    home: "Home",
    wardrobe: "Wardrobe",
    outfits: "Looks",
    studio: "AI Studio",
    chatAssistant: "Chat Assistant",
    videoAssistant: "Video Assistant",
    manual: "Manual",
    profile: "Profile"
  },
  common: {
    quickStart: "Quick Start",
    viewAll: "View all",
    upload: "Upload pieces",
    videoStylist: "Video Assistant",
    chatStylist: "Chat Assistant",
    save: "Save look",
    share: "Share card",
    openCamera: "Open camera",
    loading: "Loading...",
    noData: "Nothing here yet. Start by adding a few pieces."
  },
  home: {
    title: "Welcome back",
    subtitle: "Your personal AI styling companion.",
    summaryTitle: "Today",
    summaryBody: "Your wardrobe is ready for a fast decision."
  },
  wardrobe: {
    title: "Wardrobe",
    subtitle: "Upload, split, tag, and clean your garment library.",
    uploadTitle: "Add pieces",
    uploadBody: "Single photos can be autofilled. Tall full-body photos can be split into top and bottom."
  },
  outfits: {
    title: "Outfits",
    subtitle: "Review full looks, mark what you wore, and export a share card."
  },
  assistant: {
    title: "Styling Assistant",
    subtitle: "Use text for quick advice or video and voice for live wardrobe guidance."
  },
  profile: {
    title: "Settings",
    subtitle: "Manage location, style tags, and display preferences."
  }
} as const;

export const copy = {
  en: englishCopy,
  zh: englishCopy
} as const;

const zhCategoryMap: Record<string, GarmentCategory> = {
  "上衣": "TOP",
  "裤子": "BOTTOM",
  "下装": "BOTTOM",
  "半身裙": "BOTTOM",
  "裙子": "DRESS",
  "连衣裙": "DRESS",
  "外套": "OUTERWEAR",
  "大衣": "OUTERWEAR",
  "鞋子": "SHOES",
  "鞋": "SHOES",
  "配饰": "ACCESSORY",
  "包": "ACCESSORY"
};

const zhPatternMap: Record<string, GarmentPattern> = {
  "纯色": "SOLID",
  "素色": "SOLID",
  "条纹": "STRIPED",
  "格子": "CHECKED",
  "格纹": "CHECKED",
  "印花": "PRINTED",
  "图案": "PRINTED",
  "肋理": "TEXTURED",
  "编织": "TEXTURED"
};

const zhSeasonMap: Record<string, Season> = {
  "春季": "SPRING",
  "春": "SPRING",
  "夏季": "SUMMER",
  "夏": "SUMMER",
  "秋季": "AUTUMN",
  "秋": "AUTUMN",
  "冬季": "WINTER",
  "冬": "WINTER"
};

const zhColorMap: Record<string, string> = {
  "黑色": "Black",
  "白色": "White",
  "蓝色": "Blue",
  "深蓝": "Navy",
  "藏蓝": "Navy",
  "米色": "Cream",
  "米白": "Cream",
  "沙色": "Sand",
  "卡其": "Sand",
  "鼠尾草绿": "Sage",
  "草绿": "Sage",
  "绿色": "Green",
  "青色": "Green",
  "青": "Green",
  "紫色": "Indigo",
  "粉色": "Rose",
  "粉": "Rose",
  "玫瑰": "Rose",
  "红色": "Red",
  "酒红": "Burgundy",
  "枣红": "Burgundy",
  "银色": "Silver",
  "灰色": "Charcoal",
  "深灰": "Charcoal",
  "橄榄绿": "Olive",
  "军绿": "Olive",
  "驼色": "Camel",
  "棕色": "Brown",
  "咖啡": "Brown",
  "米驼": "Beige",
  "杏色": "Beige"
};

export function getCategoryLabel(_locale: Locale, value: GarmentCategory) {
  const key = zhCategoryMap[value] ?? value;
  return categoryLabels[key as GarmentCategory] ?? value;
}

export function getPatternLabel(_locale: Locale, value: GarmentPattern) {
  const key = zhPatternMap[value] ?? value;
  return patternLabels[key as GarmentPattern] ?? value;
}

export function getSeasonLabel(_locale: Locale, value: Season) {
  const key = zhSeasonMap[value] ?? value;
  return seasonLabels[key as Season] ?? value;
}

export function getOccasionLabel(_locale: Locale, value: Occasion) {
  return occasionLabels[value] ?? value;
}

export function garmentDisplayName(garment: {
  name: string;
  category: GarmentCategory | string;
  color: string;
}) {
  const name = garment.name.trim();
  const isCJK = /[\u4e00-\u9fff\u3400-\u4dbf\uf900-\ufaff]/.test(name);
  const isNumericId = /^\d[\d_-]*$/.test(name) || /^img[_-]?\d+/i.test(name);

  if (!name || isCJK || isNumericId) {
    const colorEn = zhColorMap[garment.color]
      ? colorOptions.find((c) => c.value === zhColorMap[garment.color])?.en ?? zhColorMap[garment.color]
      : colorOptions.find((c) => c.value === garment.color)?.en ?? garment.color;
    const catKey = (zhCategoryMap[garment.category] ?? garment.category) as GarmentCategory;
    const catEn = categoryLabels[catKey] ?? garment.category;
    return `${colorEn} ${catEn}`;
  }

  return name;
}

export function getColorLabel(_locale: Locale, value: string) {
  const mapped = zhColorMap[value];
  if (mapped) {
    const color = colorOptions.find((item) => item.value === mapped);
    return color?.en ?? mapped;
  }
  const color = colorOptions.find((item) => item.value === value);
  return color?.en ?? value;
}
