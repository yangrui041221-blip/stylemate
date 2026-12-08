import { AIStudio } from "@/components/studio/ai-studio";
import { getUserProfile, getWardrobeData } from "@/lib/queries";

export default async function StudioPage() {
  const [wardrobe, user] = await Promise.all([getWardrobeData(), getUserProfile()]);
  return <AIStudio wardrobe={wardrobe} defaultCity={user.city} />;
}
