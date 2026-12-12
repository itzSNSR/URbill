export interface Announcement {
  id: string;
  title: string;
  message: string;
  date: string;
  type: "Update" | "Notice" | "Tips" | "Important";
  priority: "Low" | "Normal" | "High";
  update?: boolean;
}

/** Developer announcements shown in the prototype. No network request is made. */
export const ANNOUNCEMENTS: Announcement[] = [
  {
    id: "a-1",
    title: "URbill 1.1 is on the way",
    message: "Quantity offers, faster search for large catalogues and better 80 mm printer alignment are included. The update is optional and never installs by itself.",
    date: "5 Dec 2025",
    type: "Update",
    priority: "High",
    update: true,
  },
  {
    id: "a-2",
    title: "New: swipe to archive bills",
    message: "Keep old bills out of the daily list without deleting them. Swipe left in History, then tap Archive. Stats still count them.",
    date: "2 Dec 2025",
    type: "Tips",
    priority: "Normal",
  },
  {
    id: "a-3",
    title: "Back up before the busy season",
    message: "Create a backup from Settings → Backup & Restore. Save it to this phone or your own Google Drive. No account with us is needed.",
    date: "28 Nov 2025",
    type: "Notice",
    priority: "Normal",
  },
  {
    id: "a-4",
    title: "UPI payments are never auto-verified",
    message: "URbill does not read your bank messages. Confirm a UPI payment only after you see it in your own UPI app. Manual confirmations are labelled on the receipt.",
    date: "20 Nov 2025",
    type: "Important",
    priority: "High",
  },
];

export const unreadAnnouncements = (read: string[], cleared: string[] = []) =>
  ANNOUNCEMENTS.filter((a) => !read.includes(a.id) && !cleared.includes(a.id));
