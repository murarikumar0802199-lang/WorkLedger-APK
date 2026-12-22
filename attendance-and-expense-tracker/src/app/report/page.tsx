import { redirect } from "next/navigation";
import ReportView from "@/components/ReportView";
import { getCurrentUser, loadUserData } from "@/lib/auth";

export const dynamic = "force-dynamic";

export default async function ReportPage() {
  const user = await getCurrentUser();
  if (!user) redirect("/login");
  const { days, entries } = await loadUserData(user.id);
  return <ReportView user={user} days={days} entries={entries} />;
}
