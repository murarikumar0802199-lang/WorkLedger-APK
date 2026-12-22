import { redirect } from "next/navigation";
import AppShell from "@/components/AppShell";
import { getCurrentUser, loadUserData } from "@/lib/auth";

export const dynamic = "force-dynamic";

export default async function HomePage() {
  const user = await getCurrentUser();
  if (!user) redirect("/login");
  const { days, entries } = await loadUserData(user.id);
  return <AppShell user={user} days={days} entries={entries} />;
}
