import React, { useEffect, useMemo, useRef, useState } from 'react';
import {
  Bell,
  Calendar as CalendarIcon,
  Check,
  CheckSquare,
  ChevronLeft,
  ChevronRight,
  Coins,
  Download,
  Edit2,
  FileSpreadsheet,
  FileText,
  IndianRupee,
  Lock,
  Moon,
  Plus,
  Share2,
  Sun,
  Trash2,
  Upload,
  Wallet,
  X,
} from 'lucide-react';

// ============================================================================
// 1. TYPES & STORAGE KEYS
// ============================================================================

type Lang = 'en' | 'hi';
type TabKey = 'calendar' | 'money' | 'reports' | 'settings';
type AttendanceStatus = 'P' | 'A' | 'HD' | 'PL' | 'WO';
type EarningMode = 'fixed' | 'hourly' | 'piece' | 'custom';
type MoneyType = 'payment' | 'advance' | 'bonus' | 'deduction';

interface AttendanceRecord {
  date: string; // YYYY-MM-DD
  status: AttendanceStatus;
  earningMode: EarningMode;
  dailyEarning: number;
  inputPrimary: number; // fixed amount, hours, or pieces
  inputRate: number; // rate/hr or rate/piece
  overtimeHours: number;
  overtimeRate: number;
  overtimeAmount: number;
  overtimeCustom: boolean;
  note: string;
}

interface MoneyEntry {
  id: string;
  date: string; // YYYY-MM-DD
  type: MoneyType;
  amount: number;
  reason: string;
  createdAt: number;
}

interface AppSettings {
  lang: Lang;
  darkMode: boolean;
  lastDailyAmount: number;
  defaultDailyRate: number; // Optional suggestion only, never forced
  defaultOtRate: number;
  yearlyLeaveQuota: number;
  pinEnabled: boolean;
  pinCode: string;
  reminderEnabled: boolean;
  reminderTime: string; // HH:MM
}

interface PersistedState {
  attendance: Record<string, AttendanceRecord>;
  moneyEntries: MoneyEntry[];
  settings: AppSettings;
}

const STORAGE_KEY = 'kaamhisab_web_v1';

const DEFAULT_SETTINGS: AppSettings = {
  lang: 'en',
  darkMode: false,
  lastDailyAmount: 600,
  defaultDailyRate: 0,
  defaultOtRate: 100,
  yearlyLeaveQuota: 12,
  pinEnabled: false,
  pinCode: '',
  reminderEnabled: false,
  reminderTime: '20:00',
};

// ============================================================================
// 2. BILINGUAL DICTIONARY (ENGLISH & HINDI)
// ============================================================================

const TRANSLATIONS = {
  en: {
    appName: 'KaamHisab',
    tabs: {
      calendar: 'Calendar',
      money: 'Money',
      reports: 'Reports',
      settings: 'Settings',
    },
    today: 'Today',
    aajPresent: 'Aaj Present',
    aajAbsent: 'Aaj Absent',
    markedPresentToast: 'Marked today Present!',
    markedAbsentToast: 'Marked today Absent',
    currentPeriod: 'Current Period',
    since: 'Since',
    allRecords: 'All records',
    daysWorked: 'Days Worked',
    overtime: 'Overtime',
    absentDays: 'Absent',
    earned: 'Earned',
    advances: 'Advances',
    prevBalance: 'Prev. Balance',
    pendingBaaki: 'Pending / Baaki',
    overpaid: 'Overpaid',
    lastPaymentDays: (days: number, pending: string) =>
      days === 0
        ? `Last payment today • Pending ${pending}`
        : days === 1
          ? `Last payment 1 day ago • Pending ${pending}`
          : `Last payment ${days} days ago • Pending ${pending}`,
    noPaymentsYet: (pending: string) => `No payments yet • Pending ${pending}`,
    paymentReceived: 'Payment Received',
    advanceBonus: 'Advance / Bonus',
    multiSelect: 'Multi-Select',
    done: 'Done',
    selectedCount: (n: number) => `${n} selected`,
    markSelected: 'Mark Selected',
    weekdays: ['Sun', 'Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat'],
    months: [
      'January', 'February', 'March', 'April', 'May', 'June',
      'July', 'August', 'September', 'October', 'November', 'December',
    ],
    monthsShort: ['Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun', 'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec'],
    statuses: {
      P: { label: 'Present', badge: 'P' },
      A: { label: 'Absent', badge: 'A' },
      HD: { label: 'Half Day', badge: 'H/D' },
      PL: { label: 'Paid Leave', badge: 'PL' },
      WO: { label: 'Holiday / Off', badge: 'WO' },
    },
    clear: 'Clear',
    aajKiKamai: "Aaj ki kamai (Today's Earning ₹)",
    modes: {
      fixed: 'Fixed',
      hourly: 'Hourly',
      piece: 'Per Piece',
      custom: 'Custom',
    },
    dayAmount: "Day's Earning (₹)",
    hours: 'Hours',
    ratePerHour: 'Rate / Hr (₹)',
    quantity: 'Pieces / Units',
    ratePerPiece: 'Rate / Piece (₹)',
    suggest50: '50% Suggest',
    totalDayEarning: 'Total Day Earning',
    optionalLeavePay: 'Optional Earning on Leave/Holiday (₹)',
    otSection: 'Overtime (Optional)',
    otHours: 'OT Hours',
    otRate: 'OT Rate / Hr (₹)',
    otCustomAmt: 'OT Amount (₹)',
    otHourlyMode: 'Hours × Rate',
    otCustomMode: 'Custom ₹',
    notePlaceholder: 'Note (work site, employer, etc.)',
    save: 'Save',
    cancel: 'Cancel',
    moneyTabs: {
      payments: 'Payment History',
      advances: 'Advance / Udhaar',
      bonusCut: 'Bonus & Cut',
    },
    addPayment: 'Record Payment Received',
    addAdvance: 'Record Advance / Udhaar',
    addBonus: 'Add Bonus / Extra',
    addDeduction: 'Add Deduction / Cut',
    bonus: 'Bonus / Extra',
    deduction: 'Deduction / Cut',
    advance: 'Advance / Udhaar',
    date: 'Date',
    amount: 'Amount (₹)',
    reason: 'Reason / Note (optional)',
    periodCovered: 'Period Covered',
    balanceAfter: 'Balance Left',
    partialHint: 'Partial payments allowed — remaining balance carries forward automatically.',
    emptyPayments: 'No payments yet. Tap "Payment Received" whenever your employer pays you.',
    emptyAdvances: 'No advances recorded. Any udhaar taken is auto-deducted from pending.',
    emptyBonusCut: 'No bonuses or deductions recorded yet.',
    paySlip: 'Pay Slip',
    summaryChart: 'Summary & Chart',
    from: 'From',
    to: 'To',
    presets: {
      current: 'Current Period',
      last: 'Last Period',
      thisMonth: 'This Month',
      lastMonth: 'Last Month',
    },
    shareWhatsApp: 'Share on WhatsApp',
    shareSlipImg: 'Download Slip Image',
    downloadPdf: 'Download PDF',
    dailyBreakdown: 'Daily Earning Breakdown',
    dailyEarnings: 'Daily Earnings',
    overtimePay: 'Overtime Pay',
    totalEarned: 'Total Earned',
    paymentsInRange: 'Payments Received',
    netDue: 'Net Due / Baaki',
    avgPerDay: 'Avg Earning / Working Day',
    monthly: 'Monthly',
    yearly: 'Yearly',
    received: 'Received',
    leaveBalance: 'Paid Leave Balance',
    leavesUsed: (used: number, quota: number) => `${used} of ${quota} paid leaves used`,
    leavesLeft: (left: number) => `${left} remaining this year`,
    noDataRange: 'No records in this date range.',
    defaultRatesTitle: 'Optional Suggested Rates',
    defaultRatesSub: 'Used only as a quick suggestion — edit any day freely.',
    defaultDailyLabel: 'Suggested Daily Rate (₹)',
    defaultOtLabel: 'Suggested OT Rate / Hr (₹)',
    yearlyQuotaLabel: 'Yearly Paid Leave Quota',
    reminderTitle: 'Daily Attendance Reminder',
    reminderBody: 'Aaj ki attendance mark karo! Tap to log work & earning.',
    testReminder: 'Test Notification',
    pinTitle: '4-Digit PIN Lock',
    enablePin: 'Protect app with 4-digit PIN',
    setPinPlaceholder: 'Enter 4-digit PIN',
    enterPinPrompt: 'Enter 4-Digit PIN to Unlock',
    wrongPin: 'Incorrect PIN. Try again.',
    backupTitle: 'Backup, Restore & Export',
    backupJson: 'Backup JSON',
    restoreJson: 'Restore JSON',
    exportCsv: 'Export CSV',
    restoredOk: 'Backup restored successfully!',
    restoreErr: 'Invalid backup file.',
  },
  hi: {
    appName: 'कामहिसाब',
    tabs: {
      calendar: 'कैलेंडर',
      money: 'लेन-देन',
      reports: 'हिसाब / पर्चा',
      settings: 'सेटिंग्स',
    },
    today: 'आज',
    aajPresent: 'आज हाज़िर',
    aajAbsent: 'आज छुट्टी',
    markedPresentToast: 'आज की हाज़िरी लग गई!',
    markedAbsentToast: 'आज गैरहाज़िर दर्ज हुआ',
    currentPeriod: 'चालू हिसाब अवधि',
    since: 'शुरू',
    allRecords: 'सभी रिकॉर्ड',
    daysWorked: 'काम के दिन',
    overtime: 'ओवरटाइम',
    absentDays: 'गैरहाज़िर',
    earned: 'कुल कमाई',
    advances: 'उधार / एडवांस',
    prevBalance: 'पिछला बाकी',
    pendingBaaki: 'बाकी रकम',
    overpaid: 'अधिक भुगतान',
    lastPaymentDays: (days: number, pending: string) =>
      days === 0
        ? `आखिरी पेमेंट आज • बाकी ${pending}`
        : days === 1
          ? `आखिरी पेमेंट 1 दिन पहले • बाकी ${pending}`
          : `आखिरी पेमेंट ${days} दिन पहले • बाकी ${pending}`,
    noPaymentsYet: (pending: string) => `अभी कोई पेमेंट नहीं • बाकी ${pending}`,
    paymentReceived: 'पेमेंट मिला',
    advanceBonus: 'एडवांस / बोनस',
    multiSelect: 'कई दिन चुनें',
    done: 'हो गया',
    selectedCount: (n: number) => `${n} दिन चुने`,
    markSelected: 'चुने दिनों पर लगाएं',
    weekdays: ['रवि', 'सोम', 'मंगल', 'बुध', 'गुरु', 'शुक्र', 'शनि'],
    months: [
      'जनवरी', 'फरवरी', 'मार्च', 'अप्रैल', 'मई', 'जून',
      'जुलाई', 'अगस्त', 'सितंबर', 'अक्टूबर', 'नवंबर', 'दिसंबर',
    ],
    monthsShort: ['जन', 'फर', 'मार्च', 'अप्रै', 'मई', 'जून', 'जुला', 'अग', 'सित', 'अक्टू', 'नव', 'दिस'],
    statuses: {
      P: { label: 'हाज़िर', badge: 'P' },
      A: { label: 'गैरहाज़िर', badge: 'A' },
      HD: { label: 'आधा दिन', badge: 'H/D' },
      PL: { label: 'पेड छुट्टी', badge: 'PL' },
      WO: { label: 'छुट्टी / ऑफ', badge: 'WO' },
    },
    clear: 'हटाएं',
    aajKiKamai: 'आज की कमाई (₹)',
    modes: {
      fixed: 'तय दिहाड़ी',
      hourly: 'घंटे अनुसार',
      piece: 'पीस अनुसार',
      custom: 'अन्य रकम',
    },
    dayAmount: 'आज की कमाई (₹)',
    hours: 'घंटे',
    ratePerHour: 'प्रति घंटा रेट (₹)',
    quantity: 'पीस / काम संख्या',
    ratePerPiece: 'प्रति पीस रेट (₹)',
    suggest50: '50% सुझाव',
    totalDayEarning: 'दिन की कुल कमाई',
    optionalLeavePay: 'छुट्टी पर कमाई (₹, वैकल्पिक)',
    otSection: 'ओवरटाइम (वैकल्पिक)',
    otHours: 'OT घंटे',
    otRate: 'OT रेट / घंटा (₹)',
    otCustomAmt: 'OT रकम (₹)',
    otHourlyMode: 'घंटे × रेट',
    otCustomMode: 'सीधी रकम ₹',
    notePlaceholder: 'नोट (साइट, मालिक का नाम, आदि)',
    save: 'सेव करें',
    cancel: 'रद्द करें',
    moneyTabs: {
      payments: 'पेमेंट इतिहास',
      advances: 'एडवांस / उधार',
      bonusCut: 'बोनस व कटौती',
    },
    addPayment: 'पेमेंट मिला दर्ज करें',
    addAdvance: 'एडवांस / उधार दर्ज करें',
    addBonus: 'बोनस / एक्स्ट्रा जोड़ें',
    addDeduction: 'कटौती दर्ज करें',
    bonus: 'बोनस / एक्स्ट्रा',
    deduction: 'कटौती',
    advance: 'एडवांस / उधार',
    date: 'तारीख',
    amount: 'रकम (₹)',
    reason: 'कारण / नोट (वैकल्पिक)',
    periodCovered: 'अवधि',
    balanceAfter: 'पेमेंट के बाद बाकी',
    partialHint: 'कम या आधा पेमेंट भी दर्ज कर सकते हैं — बचा पैसा अगले हिसाब में जुड़ जाएगा।',
    emptyPayments: 'अभी कोई पेमेंट दर्ज नहीं है। पैसा मिलने पर "पेमेंट मिला" दबाएं।',
    emptyAdvances: 'कोई एडवांस दर्ज नहीं है। लिया गया उधार अपने आप बाकी रकम से घट जाता है।',
    emptyBonusCut: 'अभी कोई बोनस या कटौती दर्ज नहीं है।',
    paySlip: 'वेतन पर्चा',
    summaryChart: 'सारांश व चार्ट',
    from: 'शुरू',
    to: 'आखिरी',
    presets: {
      current: 'चालू अवधि',
      last: 'पिछली अवधि',
      thisMonth: 'यह महीना',
      lastMonth: 'पिछला महीना',
    },
    shareWhatsApp: 'WhatsApp पर भेजें',
    shareSlipImg: 'पर्चा फोटो सेव करें',
    downloadPdf: 'PDF डाउनलोड करें',
    dailyBreakdown: 'हर दिन की कमाई',
    dailyEarnings: 'रोज़ की कमाई',
    overtimePay: 'ओवरटाइम कमाई',
    totalEarned: 'कुल कमाई',
    paymentsInRange: 'मिला पेमेंट',
    netDue: 'कुल बाकी रकम',
    avgPerDay: 'औसत कमाई / काम दिन',
    monthly: 'मासिक',
    yearly: 'सालाना',
    received: 'मिला',
    leaveBalance: 'पेड छुट्टी बैलेंस',
    leavesUsed: (used: number, quota: number) => `${quota} में से ${used} पेड छुट्टी उपयोग`,
    leavesLeft: (left: number) => `इस साल ${left} बाकी`,
    noDataRange: 'इस तारीख के बीच कोई रिकॉर्ड नहीं है।',
    defaultRatesTitle: 'सुझावित डिफ़ॉल्ट रेट (वैकल्पिक)',
    defaultRatesSub: 'सिर्फ सुझाव के लिए — आप हर दिन की कमाई बदल सकते हैं।',
    defaultDailyLabel: 'सुझावित दिहाड़ी (₹)',
    defaultOtLabel: 'सुझावित OT रेट / घंटा (₹)',
    yearlyQuotaLabel: 'सालाना पेड छुट्टी',
    reminderTitle: 'रोज़ाना हाज़िरी रिमाइंडर',
    reminderBody: 'आज की हाज़िरी लगाएं! काम और कमाई दर्ज करें।',
    testReminder: 'रिमाइंडर टेस्ट करें',
    pinTitle: '4-अंक का पिन लॉक',
    enablePin: '4-अंक का पिन लॉक लगाएं',
    setPinPlaceholder: '4-अंक का PIN डालें',
    enterPinPrompt: 'खोलने के लिए 4-अंक का PIN डालें',
    wrongPin: 'गलत PIN, फिर से कोशिश करें।',
    backupTitle: 'बैकअप, रीस्टोर और एक्सपोर्ट',
    backupJson: 'बैकअप JSON',
    restoreJson: 'रीस्टोर JSON',
    exportCsv: 'CSV एक्सपोर्ट',
    restoredOk: 'डेटा वापस आ गया!',
    restoreErr: 'बैकअप फ़ाइल सही नहीं है।',
  },
} as const;

// ============================================================================
// 3. DATE & CURRENCY UTILITIES
// ============================================================================

function toIsoDate(d: Date): string {
  const y = d.getFullYear();
  const m = String(d.getMonth() + 1).padStart(2, '0');
  const day = String(d.getDate()).padStart(2, '0');
  return `${y}-${m}-${day}`;
}

function parseIsoDate(iso: string): Date {
  const [y, m, d] = iso.split('-').map(Number);
  return new Date(y, (m || 1) - 1, d || 1);
}

function addDaysIso(iso: string, delta: number): string {
  const d = parseIsoDate(iso);
  d.setDate(d.getDate() + delta);
  return toIsoDate(d);
}

function diffDaysIso(fromIso: string, toIso: string): number {
  const a = parseIsoDate(fromIso);
  const b = parseIsoDate(toIso);
  return Math.round((b.getTime() - a.getTime()) / (1000 * 60 * 60 * 24));
}

function formatDateReadable(iso: string, lang: Lang): string {
  const [y, m, d] = iso.split('-').map(Number);
  const mName = TRANSLATIONS[lang].monthsShort[(m || 1) - 1] || '';
  return `${d} ${mName} ${y}`;
}

function formatDateShort(iso: string, lang: Lang): string {
  const [, m, d] = iso.split('-').map(Number);
  const mName = TRANSLATIONS[lang].monthsShort[(m || 1) - 1] || '';
  return `${d} ${mName}`;
}

function formatRupees(val: number, showPlus = false): string {
  const rounded = Math.round(val * 100) / 100;
  const absVal = Math.abs(rounded);
  const isWhole = Math.abs(absVal - Math.round(absVal)) < 0.005;
  const formatted = absVal.toLocaleString('en-IN', {
    maximumFractionDigits: isWhole ? 0 : 2,
    minimumFractionDigits: 0,
  });
  if (rounded < -0.005) return `-₹${formatted}`;
  if (showPlus && rounded > 0.005) return `+₹${formatted}`;
  return `₹${formatted}`;
}

// ============================================================================
// 4. UNIVERSAL EARNINGS & IRREGULAR PAY PERIOD CALCULATOR
// ============================================================================

interface ClosedPeriod {
  index: number;
  payment: MoneyEntry;
  startDate: string;
  endDate: string;
  daysWorked: number;
  periodEarned: number;
  periodAdvances: number;
  balanceAfterPayment: number;
}

const PERIOD_LINE_COLORS = [
  'bg-teal-600',
  'bg-blue-600',
  'bg-amber-600',
  'bg-purple-600',
  'bg-pink-600',
];

function computeLedger(
  attendanceMap: Record<string, AttendanceRecord>,
  moneyEntries: MoneyEntry[],
  todayIso: string,
) {
  const attList = Object.values(attendanceMap).sort((a, b) => a.date.localeCompare(b.date));
  const sortedMoney = [...moneyEntries].sort(
    (a, b) => a.date.localeCompare(b.date) || a.createdAt - b.createdAt,
  );

  const payments = sortedMoney.filter((m) => m.type === 'payment');
  const advances = sortedMoney.filter((m) => m.type === 'advance');
  const bonuses = sortedMoney.filter((m) => m.type === 'bonus');
  const deductions = sortedMoney.filter((m) => m.type === 'deduction');

  const allDates = [
    ...attList.map((a) => a.date),
    ...sortedMoney.map((m) => m.date),
  ].sort();
  const earliestDate = allDates[0] ?? null;

  const closedPeriods: ClosedPeriod[] = [];
  const datePeriodMap: Record<string, number> = {};
  let countedUpTo: string | null = null;
  let runningBalance = 0;

  payments.forEach((pay, idx) => {
    const startDate =
      idx === 0
        ? earliestDate && earliestDate < pay.date
          ? earliestDate
          : pay.date
        : pay.date > payments[idx - 1].date
          ? addDaysIso(payments[idx - 1].date, 1)
          : pay.date;

    const inPeriod = (d: string) => d <= pay.date && (countedUpTo === null || d > countedUpTo);

    const pAtt = attList.filter((a) => inPeriod(a.date));
    const pBonus = bonuses.filter((b) => inPeriod(b.date)).reduce((s, b) => s + b.amount, 0);
    const pDed = deductions.filter((d) => inPeriod(d.date)).reduce((s, d) => s + d.amount, 0);
    const pAdv = advances.filter((a) => inPeriod(a.date)).reduce((s, a) => s + a.amount, 0);

    const pDailyOt = pAtt.reduce((s, a) => s + a.dailyEarning + a.overtimeAmount, 0);
    const pEarned = pDailyOt + pBonus - pDed;

    let worked = 0;
    pAtt.forEach((a) => {
      if (a.status === 'P' || a.status === 'PL') worked += 1;
      else if (a.status === 'HD') worked += 0.5;
    });

    runningBalance = runningBalance + pEarned - pAdv - pay.amount;

    // Assign period bracket index across [startDate..pay.date]
    let cur = startDate;
    let guard = 0;
    while (cur <= pay.date && guard < 4000) {
      datePeriodMap[cur] = idx;
      cur = addDaysIso(cur, 1);
      guard++;
    }

    countedUpTo = pay.date;
    closedPeriods.push({
      index: idx,
      payment: pay,
      startDate,
      endDate: pay.date,
      daysWorked: worked,
      periodEarned: pEarned,
      periodAdvances: pAdv,
      balanceAfterPayment: runningBalance,
    });
  });

  // Current Open Period
  const isOpen = (d: string) => countedUpTo === null || d > countedUpTo;
  const openAtt = attList.filter((a) => isOpen(a.date));
  const openBonuses = bonuses.filter((b) => isOpen(b.date)).reduce((s, b) => s + b.amount, 0);
  const openDed = deductions.filter((d) => isOpen(d.date)).reduce((s, d) => s + d.amount, 0);
  const openAdv = advances.filter((a) => isOpen(a.date)).reduce((s, a) => s + a.amount, 0);

  let daysWorked = 0;
  let absentDays = 0;
  let overtimeHours = 0;
  let openDailyOt = 0;
  openAtt.forEach((a) => {
    if (a.status === 'P' || a.status === 'PL') daysWorked += 1;
    else if (a.status === 'HD') daysWorked += 0.5;
    else if (a.status === 'A') absentDays += 1;
    overtimeHours += a.overtimeHours;
    openDailyOt += a.dailyEarning + a.overtimeAmount;
  });

  const openEarned = openDailyOt + openBonuses - openDed;
  const carriedForward = runningBalance;
  const pendingAmount = carriedForward + openEarned - openAdv;

  const lastPayDate = payments.length > 0 ? payments[payments.length - 1].date : null;
  const currentStartDate = lastPayDate ? addDaysIso(lastPayDate, 1) : earliestDate;
  const daysSinceLastPayment = lastPayDate ? Math.max(0, diffDaysIso(lastPayDate, todayIso)) : null;

  if (currentStartDate) {
    const endOpen = [
      todayIso,
      ...openAtt.map((a) => a.date),
      ...sortedMoney.filter((m) => isOpen(m.date)).map((m) => m.date),
    ].sort().pop()!;
    let c = currentStartDate;
    let guard = 0;
    while (c <= endOpen && guard < 4000) {
      datePeriodMap[c] = closedPeriods.length;
      c = addDaysIso(c, 1);
      guard++;
    }
  }

  return {
    closedPeriods: [...closedPeriods].reverse(),
    datePeriodMap,
    paymentDatesSet: new Set(payments.map((p) => p.date)),
    currentPeriod: {
      startDate: currentStartDate,
      daysWorked,
      absentDays,
      overtimeHours,
      earnedInPeriod: openEarned,
      advancesInPeriod: openAdv,
      carriedForward,
      pendingAmount,
      lastPayDate,
      daysSinceLastPayment,
    },
  };
}

function buildRangeSlip(
  from: string,
  to: string,
  attendanceMap: Record<string, AttendanceRecord>,
  moneyEntries: MoneyEntry[],
) {
  const [start, end] = from <= to ? [from, to] : [to, from];
  const records = Object.values(attendanceMap)
    .filter((r) => r.date >= start && r.date <= end)
    .sort((a, b) => a.date.localeCompare(b.date));
  const money = moneyEntries.filter((m) => m.date >= start && m.date <= end);

  let present = 0;
  let absent = 0;
  let halfDay = 0;
  let paidLeave = 0;
  let holiday = 0;
  let daysWorked = 0;
  let workingForAvg = 0;
  let otHours = 0;
  let dailyEarnings = 0;
  let otPay = 0;

  records.forEach((r) => {
    if (r.status === 'P') {
      present++;
      daysWorked += 1;
      workingForAvg += 1;
    } else if (r.status === 'HD') {
      halfDay++;
      daysWorked += 0.5;
      workingForAvg += 0.5;
    } else if (r.status === 'PL') {
      paidLeave++;
      daysWorked += 1;
    } else if (r.status === 'A') absent++;
    else if (r.status === 'WO') holiday++;
    otHours += r.overtimeHours;
    dailyEarnings += r.dailyEarning;
    otPay += r.overtimeAmount;
  });

  const bonus = money.filter((m) => m.type === 'bonus').reduce((s, m) => s + m.amount, 0);
  const deductions = money.filter((m) => m.type === 'deduction').reduce((s, m) => s + m.amount, 0);
  const advances = money.filter((m) => m.type === 'advance').reduce((s, m) => s + m.amount, 0);
  const payments = money.filter((m) => m.type === 'payment').reduce((s, m) => s + m.amount, 0);
  const totalEarned = dailyEarnings + otPay + bonus - deductions;
  const netDue = totalEarned - advances - payments;
  const avgPerDay = workingForAvg > 0 ? (dailyEarnings + otPay) / workingForAvg : 0;

  return {
    start,
    end,
    records,
    present,
    absent,
    halfDay,
    paidLeave,
    holiday,
    daysWorked,
    otHours,
    dailyEarnings,
    otPay,
    bonus,
    deductions,
    totalEarned,
    advances,
    payments,
    netDue,
    avgPerDay,
  };
}

// ============================================================================
// 5. MAIN SINGLE-FILE APPLICATION COMPONENT
// ============================================================================

export default function App() {
  // Load persisted data from localStorage once on boot
  const [data, setData] = useState<PersistedState>(() => {
    try {
      const raw = localStorage.getItem(STORAGE_KEY);
      if (raw) {
        const parsed = JSON.parse(raw);
        return {
          attendance: parsed.attendance || {},
          moneyEntries: Array.isArray(parsed.moneyEntries) ? parsed.moneyEntries : [],
          settings: { ...DEFAULT_SETTINGS, ...(parsed.settings || {}) },
        };
      }
    } catch {
      // ignore corrupted storage
    }
    return { attendance: {}, moneyEntries: [], settings: DEFAULT_SETTINGS };
  });

  useEffect(() => {
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(data));
    } catch {
      // ignore quota errors
    }
  }, [data]);

  // Apply Tailwind dark mode class to document root
  useEffect(() => {
    document.documentElement.classList.toggle('dark', data.settings.darkMode);
  }, [data.settings.darkMode]);

  const { settings } = data;
  const t = TRANSLATIONS[settings.lang];
  const todayIso = toIsoDate(new Date());

  // Navigation & UI state
  const [activeTab, setActiveTab] = useState<TabKey>('calendar');
  const [calYear, setCalYear] = useState(() => new Date().getFullYear());
  const [calMonth, setCalMonth] = useState(() => new Date().getMonth()); // 0..11
  const [multiSelect, setMultiSelect] = useState(false);
  const [selectedDates, setSelectedDates] = useState<string[]>([]);
  const [toast, setToast] = useState<string | null>(null);

  // PIN unlock state
  const [unlocked, setUnlocked] = useState(() => !data.settings.pinEnabled);
  const [pinEntry, setPinEntry] = useState('');
  const [pinError, setPinError] = useState(false);

  // Modals
  const [attModalDates, setAttModalDates] = useState<string[] | null>(null);
  const [moneyModal, setMoneyModal] = useState<{
    type: MoneyType;
    allowSwitch: boolean;
    editing?: MoneyEntry;
  } | null>(null);

  const showToast = (msg: string) => {
    setToast(msg);
    window.setTimeout(() => setToast(null), 2600);
  };

  // Daily Browser Notification Reminder check (runs every minute while open)
  const lastNotifiedDateRef = useRef<string>('');
  useEffect(() => {
    if (!settings.reminderEnabled || typeof Notification === 'undefined') return;
    const id = window.setInterval(() => {
      const now = new Date();
      const hhmm = `${String(now.getHours()).padStart(2, '0')}:${String(now.getMinutes()).padStart(2, '0')}`;
      const today = toIsoDate(now);
      if (hhmm === settings.reminderTime && lastNotifiedDateRef.current !== today && Notification.permission === 'granted') {
        lastNotifiedDateRef.current = today;
        new Notification(t.appName, { body: t.reminderBody });
      }
    }, 30000);
    return () => window.clearInterval(id);
  }, [settings.reminderEnabled, settings.reminderTime, t.appName, t.reminderBody]);

  // Computed irregular pay periods & current balance
  const ledger = useMemo(
    () => computeLedger(data.attendance, data.moneyEntries, todayIso),
    [data.attendance, data.moneyEntries, todayIso],
  );

  // Quick Home actions
  const markTodayQuick = (status: 'P' | 'A') => {
    const existing = data.attendance[todayIso];
    const suggested =
      settings.lastDailyAmount > 0
        ? settings.lastDailyAmount
        : settings.defaultDailyRate > 0
          ? settings.defaultDailyRate
          : 500;
    const nextRec: AttendanceRecord =
      status === 'P'
        ? {
            date: todayIso,
            status: 'P',
            earningMode: existing?.earningMode || 'fixed',
            dailyEarning: existing && existing.dailyEarning > 0 ? existing.dailyEarning : suggested,
            inputPrimary: existing && existing.dailyEarning > 0 ? existing.inputPrimary : suggested,
            inputRate: existing?.inputRate || 0,
            overtimeHours: existing?.overtimeHours || 0,
            overtimeRate: existing?.overtimeRate || settings.defaultOtRate,
            overtimeAmount: existing?.overtimeAmount || 0,
            overtimeCustom: existing?.overtimeCustom || false,
            note: existing?.note || '',
          }
        : {
            date: todayIso,
            status: 'A',
            earningMode: 'fixed',
            dailyEarning: 0,
            inputPrimary: 0,
            inputRate: 0,
            overtimeHours: 0,
            overtimeRate: 0,
            overtimeAmount: 0,
            overtimeCustom: false,
            note: existing?.note || '',
          };

    setData((prev) => ({
      ...prev,
      attendance: { ...prev.attendance, [todayIso]: nextRec },
      settings:
        status === 'P' && nextRec.dailyEarning > 0
          ? { ...prev.settings, lastDailyAmount: nextRec.dailyEarning }
          : prev.settings,
    }));
    showToast(status === 'P' ? t.markedPresentToast : t.markedAbsentToast);
  };

  // PIN Lock Screen
  if (!unlocked && settings.pinEnabled) {
    return (
      <div className="min-h-screen flex items-center justify-center bg-[#FAF8F5] dark:bg-slate-950 p-6">
        <div className="w-full max-w-xs bg-white dark:bg-slate-900 rounded-3xl shadow-xl p-6 text-center space-y-5 border border-stone-200 dark:border-slate-800">
          <div className="mx-auto w-14 h-14 rounded-full bg-teal-100 dark:bg-teal-900/50 flex items-center justify-center text-teal-700 dark:text-teal-300">
            <Lock className="w-7 h-7" />
          </div>
          <h1 className="text-xl font-bold">{t.enterPinPrompt}</h1>
          <div className="flex justify-center gap-3">
            {[0, 1, 2, 3].map((i) => (
              <div
                key={i}
                className={`w-4 h-4 rounded-full ${
                  i < pinEntry.length ? 'bg-teal-600' : 'bg-stone-300 dark:bg-slate-700'
                }`}
              />
            ))}
          </div>
          {pinError && <p className="text-sm font-semibold text-red-600">{t.wrongPin}</p>}
          <div className="grid grid-cols-3 gap-3">
            {['1', '2', '3', '4', '5', '6', '7', '8', '9', '', '0', '⌫'].map((k, idx) =>
              k === '' ? (
                <div key={idx} />
              ) : (
                <button
                  key={idx}
                  onClick={() => {
                    if (k === '⌫') {
                      setPinEntry((p) => p.slice(0, -1));
                      setPinError(false);
                      return;
                    }
                    const next = pinEntry + k;
                    setPinEntry(next);
                    setPinError(false);
                    if (next.length === 4) {
                      if (next === settings.pinCode) {
                        setUnlocked(true);
                      } else {
                        setPinError(true);
                        setPinEntry('');
                      }
                    }
                  }}
                  className="h-14 rounded-2xl bg-stone-100 dark:bg-slate-800 hover:bg-stone-200 dark:hover:bg-slate-700 text-xl font-bold active:scale-95 transition"
                >
                  {k}
                </button>
              ),
            )}
          </div>
        </div>
      </div>
    );
  }

  return (
    <div className="min-h-screen bg-[#FAF8F5] dark:bg-slate-950 text-[#1A1E24] dark:text-slate-100 pb-24">
      {/* Top App Bar */}
      <header className="no-print sticky top-0 z-30 bg-white/90 dark:bg-slate-900/90 backdrop-blur border-b border-stone-200 dark:border-slate-800">
        <div className="max-w-2xl mx-auto px-4 h-16 flex items-center justify-between">
          <div className="flex items-center gap-2.5">
            <div className="w-9 h-9 rounded-xl bg-teal-700 text-white flex items-center justify-center font-extrabold text-lg shadow-sm">
              ₹
            </div>
            <span className="text-xl font-extrabold tracking-tight">{t.appName}</span>
          </div>
          <div className="flex items-center gap-2">
            <button
              onClick={() =>
                setData((p) => ({
                  ...p,
                  settings: { ...p.settings, darkMode: !p.settings.darkMode },
                }))
              }
              className="p-2.5 rounded-xl bg-stone-100 dark:bg-slate-800 hover:bg-stone-200 dark:hover:bg-slate-700 transition"
              aria-label="Toggle theme"
            >
              {settings.darkMode ? <Sun className="w-5 h-5 text-amber-400" /> : <Moon className="w-5 h-5" />}
            </button>
            <button
              onClick={() =>
                setData((p) => ({
                  ...p,
                  settings: { ...p.settings, lang: p.settings.lang === 'en' ? 'hi' : 'en' },
                }))
              }
              className="px-3.5 py-2 rounded-xl bg-teal-50 dark:bg-teal-900/50 text-teal-800 dark:text-teal-200 font-bold text-sm border border-teal-200 dark:border-teal-800"
            >
              {settings.lang === 'en' ? 'हिं / EN' : 'EN / हिं'}
            </button>
          </div>
        </div>
      </header>

      {/* Main Content */}
      <main className="max-w-2xl mx-auto px-4 pt-4 space-y-4">
        {activeTab === 'calendar' && (
          <CalendarHomeTab
            t={t}
            lang={settings.lang}
            todayIso={todayIso}
            calYear={calYear}
            calMonth={calMonth}
            setCalYear={setCalYear}
            setCalMonth={setCalMonth}
            attendance={data.attendance}
            ledger={ledger}
            multiSelect={multiSelect}
            setMultiSelect={(v) => {
              setMultiSelect(v);
              setSelectedDates([]);
            }}
            selectedDates={selectedDates}
            toggleSelectDate={(iso) =>
              setSelectedDates((prev) =>
                prev.includes(iso) ? prev.filter((x) => x !== iso) : [...prev, iso],
              )
            }
            onDateTap={(iso) => setAttModalDates([iso])}
            onApplyBatch={() => setAttModalDates(selectedDates)}
            onQuickPresent={() => markTodayQuick('P')}
            onQuickAbsent={() => markTodayQuick('A')}
            onOpenPayment={() => setMoneyModal({ type: 'payment', allowSwitch: false })}
            onOpenAdvanceBonus={() => setMoneyModal({ type: 'advance', allowSwitch: true })}
          />
        )}

        {activeTab === 'money' && (
          <MoneyLedgerTab
            t={t}
            lang={settings.lang}
            moneyEntries={data.moneyEntries}
            closedPeriods={ledger.closedPeriods}
            onAdd={(type, allowSwitch) => setMoneyModal({ type, allowSwitch })}
            onEdit={(entry) => setMoneyModal({ type: entry.type, allowSwitch: false, editing: entry })}
            onDelete={(id) =>
              setData((p) => ({
                ...p,
                moneyEntries: p.moneyEntries.filter((m) => m.id !== id),
              }))
            }
          />
        )}

        {activeTab === 'reports' && (
          <ReportsTab
            t={t}
            lang={settings.lang}
            todayIso={todayIso}
            attendance={data.attendance}
            moneyEntries={data.moneyEntries}
            ledger={ledger}
            yearlyQuota={settings.yearlyLeaveQuota}
          />
        )}

        {activeTab === 'settings' && (
          <SettingsTab
            t={t}
            data={data}
            setData={setData}
            showToast={showToast}
          />
        )}
      </main>

      {/* Toast Notification */}
      {toast && (
        <div className="no-print fixed bottom-24 left-1/2 -translate-x-1/2 z-50 bg-slate-900 dark:bg-white text-white dark:text-slate-900 px-5 py-3 rounded-2xl shadow-lg font-semibold text-sm">
          {toast}
        </div>
      )}

      {/* Bottom Navigation Bar */}
      <nav className="no-print fixed bottom-0 inset-x-0 z-30 bg-white/95 dark:bg-slate-900/95 backdrop-blur border-t border-stone-200 dark:border-slate-800">
        <div className="max-w-2xl mx-auto grid grid-cols-4 h-18">
          {(
            [
              { key: 'calendar', label: t.tabs.calendar, Icon: CalendarIcon },
              { key: 'money', label: t.tabs.money, Icon: Wallet },
              { key: 'reports', label: t.tabs.reports, Icon: FileText },
              { key: 'settings', label: t.tabs.settings, Icon: Bell },
            ] as const
          ).map(({ key, label, Icon }) => {
            const active = activeTab === key;
            return (
              <button
                key={key}
                onClick={() => setActiveTab(key)}
                className={`flex flex-col items-center justify-center py-2.5 gap-1 transition ${
                  active
                    ? 'text-teal-700 dark:text-teal-400 font-bold'
                    : 'text-stone-500 dark:text-slate-400'
                }`}
              >
                <div
                  className={`px-4 py-1 rounded-full ${
                    active ? 'bg-teal-100 dark:bg-teal-900/60' : ''
                  }`}
                >
                  <Icon className="w-5 h-5" />
                </div>
                <span className="text-xs">{label}</span>
              </button>
            );
          })}
        </div>
      </nav>

      {/* Attendance & Universal Daily Earning Modal */}
      {attModalDates && attModalDates.length > 0 && (
        <AttendanceModal
          t={t}
          lang={settings.lang}
          dates={attModalDates}
          existing={attModalDates.length === 1 ? data.attendance[attModalDates[0]] : undefined}
          settings={settings}
          onClose={() => setAttModalDates(null)}
          onSave={(template) => {
            setData((prev) => {
              const nextAtt = { ...prev.attendance };
              attModalDates.forEach((d) => {
                nextAtt[d] = { ...template, date: d };
              });
              const shouldUpdateLast = template.status === 'P' && template.dailyEarning > 0;
              return {
                ...prev,
                attendance: nextAtt,
                settings: shouldUpdateLast
                  ? { ...prev.settings, lastDailyAmount: template.dailyEarning }
                  : prev.settings,
              };
            });
            setMultiSelect(false);
            setSelectedDates([]);
            setAttModalDates(null);
          }}
          onClear={() => {
            setData((prev) => {
              const nextAtt = { ...prev.attendance };
              attModalDates.forEach((d) => delete nextAtt[d]);
              return { ...prev, attendance: nextAtt };
            });
            setMultiSelect(false);
            setSelectedDates([]);
            setAttModalDates(null);
          }}
        />
      )}

      {/* Money Entry Modal (Payment / Advance / Bonus / Deduction) */}
      {moneyModal && (
        <MoneyEntryModal
          t={t}
          todayIso={todayIso}
          initialType={moneyModal.type}
          allowSwitch={moneyModal.allowSwitch}
          editing={moneyModal.editing}
          suggestedAmount={
            !moneyModal.editing &&
            moneyModal.type === 'payment' &&
            ledger.currentPeriod.pendingAmount > 0
              ? ledger.currentPeriod.pendingAmount
              : undefined
          }
          onClose={() => setMoneyModal(null)}
          onSave={(entry) => {
            setData((prev) => {
              const exists = prev.moneyEntries.some((m) => m.id === entry.id);
              return {
                ...prev,
                moneyEntries: exists
                  ? prev.moneyEntries.map((m) => (m.id === entry.id ? entry : m))
                  : [...prev.moneyEntries, entry],
              };
            });
            setMoneyModal(null);
          }}
        />
      )}
    </div>
  );
}

// ============================================================================
// 6. TAB 1: CALENDAR & HOME SCREEN
// ============================================================================

function CalendarHomeTab({
  t,
  lang,
  todayIso,
  calYear,
  calMonth,
  setCalYear,
  setCalMonth,
  attendance,
  ledger,
  multiSelect,
  setMultiSelect,
  selectedDates,
  toggleSelectDate,
  onDateTap,
  onApplyBatch,
  onQuickPresent,
  onQuickAbsent,
  onOpenPayment,
  onOpenAdvanceBonus,
}: {
  t: (typeof TRANSLATIONS)[Lang];
  lang: Lang;
  todayIso: string;
  calYear: number;
  calMonth: number;
  setCalYear: (y: number) => void;
  setCalMonth: (m: number) => void;
  attendance: Record<string, AttendanceRecord>;
  ledger: ReturnType<typeof computeLedger>;
  multiSelect: boolean;
  setMultiSelect: (v: boolean) => void;
  selectedDates: string[];
  toggleSelectDate: (iso: string) => void;
  onDateTap: (iso: string) => void;
  onApplyBatch: () => void;
  onQuickPresent: () => void;
  onQuickAbsent: () => void;
  onOpenPayment: () => void;
  onOpenAdvanceBonus: () => void;
}) {
  const cp = ledger.currentPeriod;
  const pendingStr = formatRupees(cp.pendingAmount);
  const reminderText =
    cp.daysSinceLastPayment !== null
      ? t.lastPaymentDays(cp.daysSinceLastPayment, pendingStr)
      : t.noPaymentsYet(pendingStr);

  const isPositiveOrZero = cp.pendingAmount >= -0.005;

  // Calendar grid generation
  const firstDay = new Date(calYear, calMonth, 1).getDay(); // 0=Sun..6=Sat
  const daysInMonth = new Date(calYear, calMonth + 1, 0).getDate();
  const currentSysYear = new Date().getFullYear();
  const yearOptions = Array.from({ length: 12 }, (_, i) => currentSysYear - 3 + i);

  const statusStyles: Record<AttendanceStatus, { bg: string; badge: string }> = {
    P: {
      bg: 'bg-green-100 dark:bg-green-950/60 border-green-300 dark:border-green-800',
      badge: 'bg-green-600 text-white',
    },
    A: {
      bg: 'bg-red-100 dark:bg-red-950/60 border-red-300 dark:border-red-800',
      badge: 'bg-red-600 text-white',
    },
    HD: {
      bg: 'bg-amber-100 dark:bg-amber-950/60 border-amber-300 dark:border-amber-800',
      badge: 'bg-amber-500 text-white',
    },
    PL: {
      bg: 'bg-blue-100 dark:bg-blue-950/60 border-blue-300 dark:border-blue-800',
      badge: 'bg-blue-600 text-white',
    },
    WO: {
      bg: 'bg-slate-200 dark:bg-slate-800 border-slate-300 dark:border-slate-700',
      badge: 'bg-slate-600 text-white',
    },
  };

  return (
    <div className="space-y-4">
      {/* Reminder Banner */}
      <div className="flex items-center gap-2.5 bg-amber-100/90 dark:bg-amber-950/60 text-amber-950 dark:text-amber-200 px-4 py-3 rounded-2xl font-semibold text-sm border border-amber-200 dark:border-amber-800">
        <Bell className="w-5 h-5 shrink-0" />
        <span>{reminderText}</span>
      </div>

      {/* Current Period Hero Card */}
      <section className="rounded-3xl bg-gradient-to-br from-teal-700 to-teal-900 text-white p-5 shadow-md space-y-4">
        <div className="flex items-start justify-between gap-3">
          <div>
            <h2 className="text-xl font-extrabold">{t.currentPeriod}</h2>
            <p className="text-teal-100 text-sm">
              {cp.startDate ? `${t.since} ${formatDateReadable(cp.startDate, lang)}` : t.allRecords}
            </p>
          </div>
          <div
            className={`px-4 py-2 rounded-2xl text-right ${
              isPositiveOrZero ? 'bg-green-100 text-green-800' : 'bg-red-100 text-red-800'
            }`}
          >
            <div className="text-[11px] font-bold uppercase tracking-wide">
              {isPositiveOrZero ? t.pendingBaaki : t.overpaid}
            </div>
            <div className="text-2xl font-black leading-tight">{pendingStr}</div>
          </div>
        </div>

        <div className="grid grid-cols-4 gap-2">
          <div className="bg-white/15 rounded-2xl p-2.5 text-center">
            <div className="text-lg font-extrabold">{cp.daysWorked}</div>
            <div className="text-[11px] text-teal-100 truncate">{t.daysWorked}</div>
          </div>
          <div className="bg-white/15 rounded-2xl p-2.5 text-center">
            <div className="text-lg font-extrabold">{cp.overtimeHours}h</div>
            <div className="text-[11px] text-teal-100 truncate">{t.overtime}</div>
          </div>
          <div className="bg-white/15 rounded-2xl p-2.5 text-center">
            <div className="text-lg font-extrabold">{cp.absentDays}</div>
            <div className="text-[11px] text-teal-100 truncate">{t.absentDays}</div>
          </div>
          <div className="bg-white/15 rounded-2xl p-2.5 text-center">
            <div className="text-lg font-extrabold">{formatRupees(cp.earnedInPeriod)}</div>
            <div className="text-[11px] text-teal-100 truncate">{t.earned}</div>
          </div>
        </div>

        {(cp.advancesInPeriod > 0 || Math.abs(cp.carriedForward) > 0.01) && (
          <div className="flex flex-wrap justify-between gap-2 text-xs text-amber-200 font-semibold pt-1">
            {cp.advancesInPeriod > 0 && (
              <span>
                {t.advances}: -{formatRupees(cp.advancesInPeriod)}
              </span>
            )}
            {Math.abs(cp.carriedForward) > 0.01 && (
              <span className="text-teal-100">
                {t.prevBalance}: {formatRupees(cp.carriedForward, true)}
              </span>
            )}
          </div>
        )}
      </section>

      {/* One-Tap Today Buttons */}
      <div className="grid grid-cols-2 gap-3">
        <button
          onClick={onQuickPresent}
          className="h-14 rounded-2xl bg-green-600 hover:bg-green-700 text-white font-bold text-base flex items-center justify-center gap-2 shadow-sm active:scale-[0.98] transition"
        >
          <Check className="w-5 h-5" />
          {t.aajPresent}
        </button>
        <button
          onClick={onQuickAbsent}
          className="h-14 rounded-2xl bg-white dark:bg-slate-900 border-2 border-red-500 text-red-600 dark:text-red-400 font-bold text-base flex items-center justify-center gap-2 active:scale-[0.98] transition"
        >
          <X className="w-5 h-5" />
          {t.aajAbsent}
        </button>
      </div>

      {/* Payment Received & Advance/Bonus Buttons */}
      <div className="grid grid-cols-2 gap-3">
        <button
          onClick={onOpenPayment}
          className="h-13 py-3 rounded-2xl bg-amber-500 hover:bg-amber-600 text-white font-bold text-sm flex items-center justify-center gap-2 shadow-sm active:scale-[0.98] transition"
        >
          <Coins className="w-5 h-5" />
          {t.paymentReceived}
        </button>
        <button
          onClick={onOpenAdvanceBonus}
          className="h-13 py-3 rounded-2xl bg-stone-200 dark:bg-slate-800 hover:bg-stone-300 dark:hover:bg-slate-700 font-bold text-sm flex items-center justify-center gap-2 active:scale-[0.98] transition"
        >
          <Plus className="w-5 h-5" />
          {t.advanceBonus}
        </button>
      </div>

      {/* Multi-Select Bar */}
      {multiSelect && (
        <div className="flex items-center justify-between bg-teal-100 dark:bg-teal-900/60 px-4 py-3 rounded-2xl border border-teal-300 dark:border-teal-700">
          <span className="font-bold text-teal-900 dark:text-teal-100">
            {t.selectedCount(selectedDates.length)}
          </span>
          <button
            disabled={selectedDates.length === 0}
            onClick={onApplyBatch}
            className="px-4 py-2 rounded-xl bg-teal-700 text-white font-bold text-sm disabled:opacity-40"
          >
            {t.markSelected}
          </button>
        </div>
      )}

      {/* Real 7-Column Calendar Card */}
      <section className="bg-white dark:bg-slate-900 rounded-3xl p-3.5 shadow-sm border border-stone-200 dark:border-slate-800 space-y-3">
        {/* Month + Year Header */}
        <div className="flex items-center justify-between gap-2">
          <button
            onClick={() => {
              if (calMonth === 0) {
                setCalYear(calYear - 1);
                setCalMonth(11);
              } else setCalMonth(calMonth - 1);
            }}
            className="p-2.5 rounded-xl bg-stone-100 dark:bg-slate-800"
            aria-label="Previous Month"
          >
            <ChevronLeft className="w-5 h-5" />
          </button>

          <div className="flex items-center gap-2">
            <select
              value={calMonth}
              onChange={(e) => setCalMonth(Number(e.target.value))}
              className="bg-stone-100 dark:bg-slate-800 rounded-xl px-3 py-2 font-bold text-base"
            >
              {t.months.map((mName, idx) => (
                <option key={idx} value={idx}>
                  {mName}
                </option>
              ))}
            </select>
            <select
              value={calYear}
              onChange={(e) => setCalYear(Number(e.target.value))}
              className="bg-stone-100 dark:bg-slate-800 rounded-xl px-3 py-2 font-bold text-base"
            >
              {yearOptions.map((y) => (
                <option key={y} value={y}>
                  {y}
                </option>
              ))}
            </select>
          </div>

          <button
            onClick={() => {
              if (calMonth === 11) {
                setCalYear(calYear + 1);
                setCalMonth(0);
              } else setCalMonth(calMonth + 1);
            }}
            className="p-2.5 rounded-xl bg-stone-100 dark:bg-slate-800"
            aria-label="Next Month"
          >
            <ChevronRight className="w-5 h-5" />
          </button>
        </div>

        {/* Today & Multi-Select Controls */}
        <div className="flex items-center justify-between">
          <button
            onClick={() => {
              const now = new Date();
              setCalYear(now.getFullYear());
              setCalMonth(now.getMonth());
            }}
            className="px-4 py-2 rounded-xl bg-teal-50 dark:bg-teal-900/40 text-teal-800 dark:text-teal-200 font-bold text-sm"
          >
            {t.today}
          </button>
          <button
            onClick={() => setMultiSelect(!multiSelect)}
            className={`px-4 py-2 rounded-xl font-bold text-sm flex items-center gap-1.5 border ${
              multiSelect
                ? 'bg-teal-700 text-white border-teal-700'
                : 'bg-stone-100 dark:bg-slate-800 border-stone-200 dark:border-slate-700'
            }`}
          >
            <CheckSquare className="w-4 h-4" />
            {multiSelect ? t.done : t.multiSelect}
          </button>
        </div>

        {/* Sun–Sat Header */}
        <div className="grid grid-cols-7 gap-1 text-center text-xs font-bold">
          {t.weekdays.map((wd, idx) => (
            <div key={wd} className={idx === 0 ? 'text-red-600' : 'text-stone-500 dark:text-slate-400'}>
              {wd}
            </div>
          ))}
        </div>

        {/* 7-Column Square Date Cells */}
        <div className="grid grid-cols-7 gap-1.5">
          {Array.from({ length: firstDay }).map((_, i) => (
            <div key={`empty-${i}`} />
          ))}

          {Array.from({ length: daysInMonth }, (_, i) => {
            const day = i + 1;
            const iso = `${calYear}-${String(calMonth + 1).padStart(2, '0')}-${String(day).padStart(2, '0')}`;
            const rec = attendance[iso];
            const isToday = iso === todayIso;
            const isSelected = selectedDates.includes(iso);
            const isPayDate = ledger.paymentDatesSet.has(iso);
            const periodIdx = ledger.datePeriodMap[iso];
            const stStyle = rec ? statusStyles[rec.status] : null;
            const totalDayPay = rec ? rec.dailyEarning + rec.overtimeAmount : 0;

            return (
              <button
                key={iso}
                onClick={() => (multiSelect ? toggleSelectDate(iso) : onDateTap(iso))}
                className={`relative h-16 rounded-xl border p-1 flex flex-col justify-between text-left transition active:scale-95 ${
                  stStyle
                    ? stStyle.bg
                    : 'bg-stone-50 dark:bg-slate-800/50 border-stone-200 dark:border-slate-800'
                } ${isToday ? 'ring-2 ring-blue-600 ring-offset-1 dark:ring-offset-slate-900' : ''} ${
                  isSelected ? 'ring-2 ring-teal-600' : ''
                }`}
              >
                <div className="flex items-start justify-between w-full">
                  <span className={`text-xs font-bold ${isToday ? 'text-blue-600 dark:text-blue-400' : ''}`}>
                    {day}
                  </span>
                  {rec && stStyle && (
                    <span className={`text-[9px] font-black px-1.5 py-0.5 rounded-full leading-none ${stStyle.badge}`}>
                      {t.statuses[rec.status].badge}
                    </span>
                  )}
                </div>

                {/* Middle: Payment coin + OT hours */}
                <div className="flex items-center justify-center gap-0.5 min-h-[14px]">
                  {isPayDate && <Coins className="w-3.5 h-3.5 text-amber-500" />}
                  {rec && rec.overtimeHours > 0 && (
                    <span className="text-[9px] font-bold text-amber-700 dark:text-amber-300">
                      +{rec.overtimeHours}h
                    </span>
                  )}
                </div>

                {/* Bottom: Daily Earning ₹ + Pay Period bracket bar */}
                <div className="w-full text-center">
                  {totalDayPay > 0 && (
                    <div className="text-[10px] font-bold leading-none truncate">
                      ₹{Math.round(totalDayPay)}
                    </div>
                  )}
                  {periodIdx !== undefined && (
                    <div
                      className={`mt-0.5 h-1 w-full rounded-full opacity-75 ${
                        PERIOD_LINE_COLORS[periodIdx % PERIOD_LINE_COLORS.length]
                      }`}
                    />
                  )}
                </div>
              </button>
            );
          })}
        </div>

        {/* Legend */}
        <div className="flex flex-wrap gap-3 pt-1 text-xs">
          {(['P', 'HD', 'A', 'PL', 'WO'] as AttendanceStatus[]).map((st) => (
            <div key={st} className="flex items-center gap-1.5">
              <span className={`px-1.5 py-0.5 rounded-full text-[10px] font-bold ${statusStyles[st].badge}`}>
                {t.statuses[st].badge}
              </span>
              <span>{t.statuses[st].label}</span>
            </div>
          ))}
        </div>
      </section>
    </div>
  );
}

// ============================================================================
// 7. ATTENDANCE & UNIVERSAL EARNING MODAL
// ============================================================================

function AttendanceModal({
  t,
  lang,
  dates,
  existing,
  settings,
  onClose,
  onSave,
  onClear,
}: {
  t: (typeof TRANSLATIONS)[Lang];
  lang: Lang;
  dates: string[];
  existing?: AttendanceRecord;
  settings: AppSettings;
  onClose: () => void;
  onSave: (record: AttendanceRecord) => void;
  onClear: () => void;
}) {
  const suggestedFull =
    existing && existing.dailyEarning > 0
      ? existing.dailyEarning
      : settings.lastDailyAmount > 0
        ? settings.lastDailyAmount
        : settings.defaultDailyRate > 0
          ? settings.defaultDailyRate
          : 500;

  const [status, setStatus] = useState<AttendanceStatus>(existing?.status || 'P');
  const [mode, setMode] = useState<EarningMode>(existing?.earningMode || 'fixed');
  const [fixedAmt, setFixedAmt] = useState<string>(
    String(existing ? existing.dailyEarning || suggestedFull : suggestedFull),
  );
  const [qty, setQty] = useState<string>(
    String(existing && (existing.earningMode === 'hourly' || existing.earningMode === 'piece') ? existing.inputPrimary : 8),
  );
  const [rate, setRate] = useState<string>(String(existing?.inputRate || 100));
  const [leavePaidAmt, setLeavePaidAmt] = useState<string>(
    String(existing && (existing.status === 'PL' || existing.status === 'WO') ? existing.dailyEarning : 0),
  );

  const [otEnabled, setOtEnabled] = useState<boolean>(
    Boolean(existing && (existing.overtimeHours > 0 || existing.overtimeAmount > 0)),
  );
  const [otCustom, setOtCustom] = useState<boolean>(existing?.overtimeCustom || false);
  const [otHours, setOtHours] = useState<string>(String(existing?.overtimeHours || 2));
  const [otRate, setOtRate] = useState<string>(String(existing?.overtimeRate || settings.defaultOtRate));
  const [otCustomAmt, setOtCustomAmt] = useState<string>(String(existing?.overtimeAmount || 200));
  const [note, setNote] = useState<string>(existing?.note || '');

  const computedDaily = useMemo(() => {
    if (status === 'A') return 0;
    if (status === 'PL' || status === 'WO') return Math.max(0, Number(leavePaidAmt) || 0);
    if (mode === 'fixed' || mode === 'custom') return Math.max(0, Number(fixedAmt) || 0);
    return Math.max(0, (Number(qty) || 0) * (Number(rate) || 0));
  }, [status, mode, fixedAmt, qty, rate, leavePaidAmt]);

  const computedOtHours = otEnabled && status !== 'A' ? Math.max(0, Number(otHours) || 0) : 0;
  const computedOtPay =
    otEnabled && status !== 'A'
      ? otCustom
        ? Math.max(0, Number(otCustomAmt) || 0)
        : computedOtHours * Math.max(0, Number(otRate) || 0)
      : 0;

  const title =
    dates.length === 1 ? formatDateReadable(dates[0], lang) : t.selectedCount(dates.length);

  return (
    <div className="fixed inset-0 z-50 bg-black/50 flex items-end sm:items-center justify-center p-0 sm:p-4">
      <div className="w-full max-w-lg bg-white dark:bg-slate-900 rounded-t-3xl sm:rounded-3xl max-h-[92vh] overflow-y-auto p-5 space-y-4 shadow-2xl">
        <div className="flex items-center justify-between">
          <h3 className="text-xl font-extrabold">{title}</h3>
          <div className="flex items-center gap-2">
            {(existing || dates.length > 1) && (
              <button
                onClick={onClear}
                className="px-3 py-1.5 rounded-xl border border-red-300 text-red-600 text-sm font-bold"
              >
                {t.clear}
              </button>
            )}
            <button onClick={onClose} className="p-2 rounded-xl bg-stone-100 dark:bg-slate-800">
              <X className="w-5 h-5" />
            </button>
          </div>
        </div>

        {/* 5 Big Status Buttons */}
        <div className="grid grid-cols-2 sm:grid-cols-3 gap-2">
          {(
            [
              { st: 'P', color: 'border-green-600 bg-green-600 text-white', idle: 'border-green-300 bg-green-50 dark:bg-green-950/40' },
              { st: 'HD', color: 'border-amber-500 bg-amber-500 text-white', idle: 'border-amber-300 bg-amber-50 dark:bg-amber-950/40' },
              { st: 'A', color: 'border-red-600 bg-red-600 text-white', idle: 'border-red-300 bg-red-50 dark:bg-red-950/40' },
              { st: 'PL', color: 'border-blue-600 bg-blue-600 text-white', idle: 'border-blue-300 bg-blue-50 dark:bg-blue-950/40' },
              { st: 'WO', color: 'border-slate-600 bg-slate-600 text-white', idle: 'border-slate-300 bg-slate-100 dark:bg-slate-800' },
            ] as const
          ).map(({ st, color, idle }) => (
            <button
              key={st}
              onClick={() => {
                setStatus(st);
                if (st === 'HD' && !existing) setFixedAmt(String(Math.round(suggestedFull * 0.5)));
                if (st === 'P' && Number(fixedAmt) <= 0) setFixedAmt(String(suggestedFull));
              }}
              className={`min-h-[48px] px-3 py-2.5 rounded-2xl border-2 font-bold text-sm flex items-center gap-2 transition ${
                status === st ? color : idle
              }`}
            >
              <span className="px-1.5 py-0.5 rounded-full bg-black/20 text-xs">{t.statuses[st].badge}</span>
              <span>{t.statuses[st].label}</span>
            </button>
          ))}
        </div>

        {/* Earning Entry for Present / Half Day */}
        {(status === 'P' || status === 'HD') && (
          <div className="bg-stone-100 dark:bg-slate-800/70 rounded-2xl p-4 space-y-3">
            <div className="flex items-center justify-between gap-2">
              <span className="font-bold text-sm">{t.aajKiKamai}</span>
              {status === 'HD' && (
                <button
                  onClick={() => {
                    setMode('fixed');
                    setFixedAmt(String(Math.round(suggestedFull * 0.5)));
                  }}
                  className="px-3 py-1 rounded-xl bg-amber-200 dark:bg-amber-900 text-amber-900 dark:text-amber-100 text-xs font-bold"
                >
                  {t.suggest50}: {formatRupees(suggestedFull * 0.5)}
                </button>
              )}
            </div>

            <div className="grid grid-cols-4 gap-1.5">
              {(['fixed', 'hourly', 'piece', 'custom'] as EarningMode[]).map((m) => (
                <button
                  key={m}
                  onClick={() => setMode(m)}
                  className={`py-2 px-1 rounded-xl text-xs font-bold border ${
                    mode === m
                      ? 'bg-teal-700 text-white border-teal-700'
                      : 'bg-white dark:bg-slate-900 border-stone-300 dark:border-slate-700'
                  }`}
                >
                  {t.modes[m]}
                </button>
              ))}
            </div>

            {mode === 'fixed' || mode === 'custom' ? (
              <div>
                <label className="block text-xs font-semibold mb-1">{t.dayAmount}</label>
                <div className="relative">
                  <IndianRupee className="w-4 h-4 absolute left-3 top-3.5 text-stone-400" />
                  <input
                    type="number"
                    value={fixedAmt}
                    onChange={(e) => setFixedAmt(e.target.value)}
                    className="w-full pl-9 pr-3 py-2.5 rounded-xl bg-white dark:bg-slate-900 border border-stone-300 dark:border-slate-700 font-bold text-lg"
                  />
                </div>
              </div>
            ) : (
              <div className="grid grid-cols-2 gap-2.5">
                <div>
                  <label className="block text-xs font-semibold mb-1">
                    {mode === 'hourly' ? t.hours : t.quantity}
                  </label>
                  <input
                    type="number"
                    value={qty}
                    onChange={(e) => setQty(e.target.value)}
                    className="w-full px-3 py-2.5 rounded-xl bg-white dark:bg-slate-900 border border-stone-300 dark:border-slate-700 font-bold"
                  />
                </div>
                <div>
                  <label className="block text-xs font-semibold mb-1">
                    {mode === 'hourly' ? t.ratePerHour : t.ratePerPiece}
                  </label>
                  <input
                    type="number"
                    value={rate}
                    onChange={(e) => setRate(e.target.value)}
                    className="w-full px-3 py-2.5 rounded-xl bg-white dark:bg-slate-900 border border-stone-300 dark:border-slate-700 font-bold"
                  />
                </div>
              </div>
            )}

            <div className="flex justify-between items-center pt-1">
              <span className="text-sm font-semibold">{t.totalDayEarning}</span>
              <span className="text-xl font-black text-teal-700 dark:text-teal-400">
                {formatRupees(computedDaily)}
              </span>
            </div>
          </div>
        )}

        {/* Optional Pay for Leave / Holiday */}
        {(status === 'PL' || status === 'WO') && (
          <div className="bg-stone-100 dark:bg-slate-800/70 rounded-2xl p-3.5">
            <label className="block text-xs font-semibold mb-1">{t.optionalLeavePay}</label>
            <input
              type="number"
              value={leavePaidAmt}
              onChange={(e) => setLeavePaidAmt(e.target.value)}
              className="w-full px-3 py-2 rounded-xl bg-white dark:bg-slate-900 border border-stone-300 dark:border-slate-700 font-bold"
            />
          </div>
        )}

        {/* Overtime */}
        {status !== 'A' && (
          <div className="bg-stone-100 dark:bg-slate-800/70 rounded-2xl p-4 space-y-3">
            <label className="flex items-center justify-between font-bold text-sm cursor-pointer">
              <span>{t.otSection}</span>
              <input
                type="checkbox"
                checked={otEnabled}
                onChange={(e) => setOtEnabled(e.target.checked)}
                className="w-5 h-5 accent-teal-700"
              />
            </label>
            {otEnabled && (
              <>
                <div className="flex gap-2">
                  <button
                    onClick={() => setOtCustom(false)}
                    className={`flex-1 py-1.5 rounded-xl text-xs font-bold border ${
                      !otCustom ? 'bg-teal-700 text-white border-teal-700' : 'bg-white dark:bg-slate-900'
                    }`}
                  >
                    {t.otHourlyMode}
                  </button>
                  <button
                    onClick={() => setOtCustom(true)}
                    className={`flex-1 py-1.5 rounded-xl text-xs font-bold border ${
                      otCustom ? 'bg-teal-700 text-white border-teal-700' : 'bg-white dark:bg-slate-900'
                    }`}
                  >
                    {t.otCustomMode}
                  </button>
                </div>
                <div className="grid grid-cols-2 gap-2.5">
                  <div>
                    <label className="block text-xs font-semibold mb-1">{t.otHours}</label>
                    <input
                      type="number"
                      value={otHours}
                      onChange={(e) => setOtHours(e.target.value)}
                      className="w-full px-3 py-2 rounded-xl bg-white dark:bg-slate-900 border border-stone-300 dark:border-slate-700 font-bold"
                    />
                  </div>
                  {!otCustom ? (
                    <div>
                      <label className="block text-xs font-semibold mb-1">{t.otRate}</label>
                      <input
                        type="number"
                        value={otRate}
                        onChange={(e) => setOtRate(e.target.value)}
                        className="w-full px-3 py-2 rounded-xl bg-white dark:bg-slate-900 border border-stone-300 dark:border-slate-700 font-bold"
                      />
                    </div>
                  ) : (
                    <div>
                      <label className="block text-xs font-semibold mb-1">{t.otCustomAmt}</label>
                      <input
                        type="number"
                        value={otCustomAmt}
                        onChange={(e) => setOtCustomAmt(e.target.value)}
                        className="w-full px-3 py-2 rounded-xl bg-white dark:bg-slate-900 border border-stone-300 dark:border-slate-700 font-bold"
                      />
                    </div>
                  )}
                </div>
                <div className="text-xs font-bold text-amber-700 dark:text-amber-300">
                  +{computedOtHours}h = {formatRupees(computedOtPay)}
                </div>
              </>
            )}
          </div>
        )}

        <input
          type="text"
          value={note}
          onChange={(e) => setNote(e.target.value)}
          placeholder={t.notePlaceholder}
          className="w-full px-4 py-3 rounded-2xl bg-stone-100 dark:bg-slate-800 border border-stone-200 dark:border-slate-700 text-sm"
        />

        <div className="flex gap-3 pt-1">
          <button
            onClick={onClose}
            className="flex-1 h-13 py-3 rounded-2xl border border-stone-300 dark:border-slate-700 font-bold"
          >
            {t.cancel}
          </button>
          <button
            onClick={() =>
              onSave({
                date: dates[0],
                status,
                earningMode: mode,
                dailyEarning: computedDaily,
                inputPrimary: mode === 'hourly' || mode === 'piece' ? Number(qty) || 0 : computedDaily,
                inputRate: mode === 'hourly' || mode === 'piece' ? Number(rate) || 0 : 0,
                overtimeHours: computedOtHours,
                overtimeRate: Number(otRate) || 0,
                overtimeAmount: computedOtPay,
                overtimeCustom: otCustom,
                note: note.trim(),
              })
            }
            className="flex-[1.5] h-13 py-3 rounded-2xl bg-teal-700 hover:bg-teal-800 text-white font-bold"
          >
            {t.save} ({formatRupees(computedDaily + computedOtPay)})
          </button>
        </div>
      </div>
    </div>
  );
}

// ============================================================================
// 8. MONEY ENTRY MODAL & TAB 2: PAYMENT HISTORY / ADVANCES / BONUS & CUT
// ============================================================================

function MoneyEntryModal({
  t,
  todayIso,
  initialType,
  allowSwitch,
  editing,
  suggestedAmount,
  onClose,
  onSave,
}: {
  t: (typeof TRANSLATIONS)[Lang];
  todayIso: string;
  initialType: MoneyType;
  allowSwitch: boolean;
  editing?: MoneyEntry;
  suggestedAmount?: number;
  onClose: () => void;
  onSave: (entry: MoneyEntry) => void;
}) {
  const [type, setType] = useState<MoneyType>(editing?.type || initialType);
  const [date, setDate] = useState<string>(editing?.date || todayIso);
  const [amount, setAmount] = useState<string>(
    editing ? String(editing.amount) : suggestedAmount ? String(Math.round(suggestedAmount)) : '',
  );
  const [reason, setReason] = useState<string>(editing?.reason || '');

  const heading =
    type === 'payment'
      ? t.addPayment
      : type === 'advance'
        ? t.addAdvance
        : type === 'bonus'
          ? t.addBonus
          : t.addDeduction;

  return (
    <div className="fixed inset-0 z-50 bg-black/50 flex items-end sm:items-center justify-center p-0 sm:p-4">
      <div className="w-full max-w-md bg-white dark:bg-slate-900 rounded-t-3xl sm:rounded-3xl p-5 space-y-4 shadow-2xl">
        <div className="flex items-center justify-between">
          <h3 className="text-xl font-extrabold">{heading}</h3>
          <button onClick={onClose} className="p-2 rounded-xl bg-stone-100 dark:bg-slate-800">
            <X className="w-5 h-5" />
          </button>
        </div>

        {allowSwitch && (
          <div className="grid grid-cols-2 gap-2">
            {(
              [
                ['advance', t.advance],
                ['bonus', t.bonus],
                ['deduction', t.deduction],
                ['payment', t.paymentReceived],
              ] as [MoneyType, string][]
            ).map(([k, label]) => (
              <button
                key={k}
                onClick={() => setType(k)}
                className={`py-2 px-3 rounded-xl text-xs font-bold border ${
                  type === k
                    ? 'bg-teal-700 text-white border-teal-700'
                    : 'bg-stone-100 dark:bg-slate-800 border-stone-200 dark:border-slate-700'
                }`}
              >
                {label}
              </button>
            ))}
          </div>
        )}

        {type === 'payment' && <p className="text-xs text-stone-500 dark:text-slate-400">{t.partialHint}</p>}

        <div>
          <label className="block text-xs font-semibold mb-1">{t.date}</label>
          <input
            type="date"
            value={date}
            onChange={(e) => setDate(e.target.value)}
            className="w-full px-4 py-3 rounded-2xl bg-stone-100 dark:bg-slate-800 border border-stone-200 dark:border-slate-700 font-semibold"
          />
        </div>

        <div>
          <label className="block text-xs font-semibold mb-1">{t.amount}</label>
          <input
            type="number"
            value={amount}
            onChange={(e) => setAmount(e.target.value)}
            placeholder="0"
            className="w-full px-4 py-3 rounded-2xl bg-stone-100 dark:bg-slate-800 border border-stone-200 dark:border-slate-700 font-extrabold text-xl"
          />
        </div>

        <input
          type="text"
          value={reason}
          onChange={(e) => setReason(e.target.value)}
          placeholder={t.reason}
          className="w-full px-4 py-3 rounded-2xl bg-stone-100 dark:bg-slate-800 border border-stone-200 dark:border-slate-700 text-sm"
        />

        <div className="flex gap-3">
          <button
            onClick={onClose}
            className="flex-1 py-3 rounded-2xl border border-stone-300 dark:border-slate-700 font-bold"
          >
            {t.cancel}
          </button>
          <button
            disabled={(Number(amount) || 0) <= 0}
            onClick={() =>
              onSave({
                id: editing?.id || `${Date.now()}_${Math.random().toString(36).slice(2, 7)}`,
                date,
                type,
                amount: Math.max(0, Number(amount) || 0),
                reason: reason.trim(),
                createdAt: editing?.createdAt || Date.now(),
              })
            }
            className="flex-[1.4] py-3 rounded-2xl bg-teal-700 hover:bg-teal-800 text-white font-bold disabled:opacity-40"
          >
            {t.save}
          </button>
        </div>
      </div>
    </div>
  );
}

function MoneyLedgerTab({
  t,
  lang,
  moneyEntries,
  closedPeriods,
  onAdd,
  onEdit,
  onDelete,
}: {
  t: (typeof TRANSLATIONS)[Lang];
  lang: Lang;
  moneyEntries: MoneyEntry[];
  closedPeriods: ClosedPeriod[];
  onAdd: (type: MoneyType, allowSwitch: boolean) => void;
  onEdit: (entry: MoneyEntry) => void;
  onDelete: (id: string) => void;
}) {
  const [subTab, setSubTab] = useState<'payments' | 'advances' | 'bonusCut'>('payments');
  const advances = moneyEntries
    .filter((m) => m.type === 'advance')
    .sort((a, b) => b.date.localeCompare(a.date));
  const bonusCut = moneyEntries
    .filter((m) => m.type === 'bonus' || m.type === 'deduction')
    .sort((a, b) => b.date.localeCompare(a.date));

  return (
    <div className="space-y-4">
      <div className="grid grid-cols-3 gap-2 bg-stone-200/70 dark:bg-slate-800 p-1 rounded-2xl">
        {(['payments', 'advances', 'bonusCut'] as const).map((k) => (
          <button
            key={k}
            onClick={() => setSubTab(k)}
            className={`py-2.5 px-2 rounded-xl text-xs font-bold transition ${
              subTab === k
                ? 'bg-white dark:bg-slate-900 shadow-sm text-teal-800 dark:text-teal-300'
                : 'text-stone-600 dark:text-slate-400'
            }`}
          >
            {t.moneyTabs[k]}
          </button>
        ))}
      </div>

      {subTab === 'payments' && (
        <>
          <button
            onClick={() => onAdd('payment', false)}
            className="w-full py-3.5 rounded-2xl bg-amber-500 hover:bg-amber-600 text-white font-bold flex items-center justify-center gap-2"
          >
            <Plus className="w-5 h-5" />
            {t.addPayment}
          </button>
          {closedPeriods.length === 0 ? (
            <div className="bg-white dark:bg-slate-900 rounded-2xl p-6 text-center text-stone-500 border border-stone-200 dark:border-slate-800">
              {t.emptyPayments}
            </div>
          ) : (
            <div className="space-y-3">
              {closedPeriods.map((cp) => (
                <div
                  key={cp.payment.id}
                  className="bg-white dark:bg-slate-900 rounded-2xl p-4 shadow-sm border border-stone-200 dark:border-slate-800 space-y-2"
                >
                  <div className="flex items-start justify-between">
                    <div className="flex items-center gap-2.5">
                      <Coins className="w-6 h-6 text-amber-500" />
                      <div>
                        <div className="text-xl font-extrabold">{formatRupees(cp.payment.amount)}</div>
                        <div className="text-xs text-stone-500">{formatDateReadable(cp.payment.date, lang)}</div>
                      </div>
                    </div>
                    <div className="flex gap-1">
                      <button onClick={() => onEdit(cp.payment)} className="p-2 rounded-xl hover:bg-stone-100 dark:hover:bg-slate-800">
                        <Edit2 className="w-4 h-4" />
                      </button>
                      <button onClick={() => onDelete(cp.payment.id)} className="p-2 rounded-xl text-red-600 hover:bg-red-50 dark:hover:bg-red-950/40">
                        <Trash2 className="w-4 h-4" />
                      </button>
                    </div>
                  </div>
                  {cp.payment.reason && <p className="text-sm text-stone-600 dark:text-slate-300">{cp.payment.reason}</p>}
                  <div className="border-t border-stone-100 dark:border-slate-800 pt-2 flex flex-wrap justify-between gap-2 text-xs">
                    <span>
                      {t.periodCovered}: {formatDateShort(cp.startDate, lang)} → {formatDateShort(cp.endDate, lang)}
                    </span>
                    <span className="font-bold">
                      {t.daysWorked}: {cp.daysWorked}
                    </span>
                  </div>
                  <div className="flex justify-between items-center text-xs">
                    <span className="text-stone-500">
                      {t.earned}: {formatRupees(cp.periodEarned)}
                    </span>
                    <span
                      className={`px-2.5 py-1 rounded-lg font-bold ${
                        cp.balanceAfterPayment >= -0.005
                          ? 'bg-green-100 text-green-800 dark:bg-green-950/60 dark:text-green-300'
                          : 'bg-red-100 text-red-800 dark:bg-red-950/60 dark:text-red-300'
                      }`}
                    >
                      {t.balanceAfter}: {formatRupees(cp.balanceAfterPayment)}
                    </span>
                  </div>
                </div>
              ))}
            </div>
          )}
        </>
      )}

      {subTab === 'advances' && (
        <>
          <button
            onClick={() => onAdd('advance', false)}
            className="w-full py-3.5 rounded-2xl bg-amber-600 hover:bg-amber-700 text-white font-bold flex items-center justify-center gap-2"
          >
            <Plus className="w-5 h-5" />
            {t.addAdvance}
          </button>
          {advances.length === 0 ? (
            <div className="bg-white dark:bg-slate-900 rounded-2xl p-6 text-center text-stone-500 border border-stone-200 dark:border-slate-800">
              {t.emptyAdvances}
            </div>
          ) : (
            <div className="space-y-2.5">
              {advances.map((a) => (
                <SimpleEntryCard key={a.id} entry={a} badge={t.advance} color="bg-amber-100 text-amber-800" lang={lang} onEdit={() => onEdit(a)} onDelete={() => onDelete(a.id)} />
              ))}
            </div>
          )}
        </>
      )}

      {subTab === 'bonusCut' && (
        <>
          <div className="grid grid-cols-2 gap-3">
            <button
              onClick={() => onAdd('bonus', false)}
              className="py-3.5 rounded-2xl bg-green-600 hover:bg-green-700 text-white font-bold flex items-center justify-center gap-1.5 text-sm"
            >
              <Plus className="w-4 h-4" />
              {t.bonus}
            </button>
            <button
              onClick={() => onAdd('deduction', false)}
              className="py-3.5 rounded-2xl bg-red-600 hover:bg-red-700 text-white font-bold flex items-center justify-center gap-1.5 text-sm"
            >
              <Plus className="w-4 h-4" />
              {t.deduction}
            </button>
          </div>
          {bonusCut.length === 0 ? (
            <div className="bg-white dark:bg-slate-900 rounded-2xl p-6 text-center text-stone-500 border border-stone-200 dark:border-slate-800">
              {t.emptyBonusCut}
            </div>
          ) : (
            <div className="space-y-2.5">
              {bonusCut.map((m) => (
                <SimpleEntryCard
                  key={m.id}
                  entry={m}
                  badge={m.type === 'bonus' ? t.bonus : t.deduction}
                  color={m.type === 'bonus' ? 'bg-green-100 text-green-800' : 'bg-red-100 text-red-800'}
                  lang={lang}
                  onEdit={() => onEdit(m)}
                  onDelete={() => onDelete(m.id)}
                />
              ))}
            </div>
          )}
        </>
      )}
    </div>
  );
}

function SimpleEntryCard({
  entry,
  badge,
  color,
  lang,
  onEdit,
  onDelete,
}: {
  entry: MoneyEntry;
  badge: string;
  color: string;
  lang: Lang;
  onEdit: () => void;
  onDelete: () => void;
}) {
  return (
    <div className="bg-white dark:bg-slate-900 rounded-2xl p-4 border border-stone-200 dark:border-slate-800 flex items-center justify-between">
      <div className="space-y-1">
        <span className={`inline-block text-[11px] font-bold px-2.5 py-0.5 rounded-lg ${color}`}>{badge}</span>
        <div className="text-lg font-extrabold">{formatRupees(entry.amount)}</div>
        <div className="text-xs text-stone-500">
          {formatDateReadable(entry.date, lang)}
          {entry.reason ? ` • ${entry.reason}` : ''}
        </div>
      </div>
      <div className="flex gap-1">
        <button onClick={onEdit} className="p-2 rounded-xl hover:bg-stone-100 dark:hover:bg-slate-800">
          <Edit2 className="w-4 h-4" />
        </button>
        <button onClick={onDelete} className="p-2 rounded-xl text-red-600 hover:bg-red-50 dark:hover:bg-red-950/40">
          <Trash2 className="w-4 h-4" />
        </button>
      </div>
    </div>
  );
}

// ============================================================================
// 9. TAB 3: PAY SLIP, WHATSAPP SHARE, PDF DOWNLOAD, SUMMARY & BAR CHART
// ============================================================================

function ReportsTab({
  t,
  lang,
  todayIso,
  attendance,
  moneyEntries,
  ledger,
  yearlyQuota,
}: {
  t: (typeof TRANSLATIONS)[Lang];
  lang: Lang;
  todayIso: string;
  attendance: Record<string, AttendanceRecord>;
  moneyEntries: MoneyEntry[];
  ledger: ReturnType<typeof computeLedger>;
  yearlyQuota: number;
}) {
  const [subTab, setSubTab] = useState<'slip' | 'summary'>('slip');
  const now = new Date();
  const monthStartIso = `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}-01`;
  const [fromDate, setFromDate] = useState<string>(ledger.currentPeriod.startDate || monthStartIso);
  const [toDate, setToDate] = useState<string>(todayIso);

  const slip = useMemo(
    () => buildRangeSlip(fromDate, toDate, attendance, moneyEntries),
    [fromDate, toDate, attendance, moneyEntries],
  );

  // Summary chart state
  const [isYearly, setIsYearly] = useState(false);
  const [sumYear, setSumYear] = useState(now.getFullYear());
  const [sumMonth, setSumMonth] = useState(now.getMonth()); // 0..11

  const summaryData = useMemo(() => {
    const start = isYearly
      ? `${sumYear}-01-01`
      : `${sumYear}-${String(sumMonth + 1).padStart(2, '0')}-01`;
    const lastDay = isYearly ? 31 : new Date(sumYear, sumMonth + 1, 0).getDate();
    const end = isYearly
      ? `${sumYear}-12-31`
      : `${sumYear}-${String(sumMonth + 1).padStart(2, '0')}-${String(lastDay).padStart(2, '0')}`;
    const main = buildRangeSlip(start, end, attendance, moneyEntries);

    const bars = isYearly
      ? Array.from({ length: 12 }, (_, m) => {
          const ld = new Date(sumYear, m + 1, 0).getDate();
          const s = `${sumYear}-${String(m + 1).padStart(2, '0')}-01`;
          const e = `${sumYear}-${String(m + 1).padStart(2, '0')}-${String(ld).padStart(2, '0')}`;
          const b = buildRangeSlip(s, e, attendance, moneyEntries);
          return { label: t.monthsShort[m], earned: b.totalEarned, received: b.payments };
        })
      : [
          [1, 7],
          [8, 14],
          [15, 21],
          [22, lastDay],
        ].map(([a, b], i) => {
          const s = `${sumYear}-${String(sumMonth + 1).padStart(2, '0')}-${String(a).padStart(2, '0')}`;
          const e = `${sumYear}-${String(sumMonth + 1).padStart(2, '0')}-${String(b).padStart(2, '0')}`;
          const w = buildRangeSlip(s, e, attendance, moneyEntries);
          return { label: `W${i + 1}`, earned: w.totalEarned, received: w.payments };
        });

    const maxBar = Math.max(100, ...bars.flatMap((b) => [b.earned, b.received]));
    const leavesUsed = Object.values(attendance).filter(
      (r) => r.date.startsWith(`${sumYear}-`) && r.status === 'PL',
    ).length;

    return { main, bars, maxBar, leavesUsed };
  }, [isYearly, sumYear, sumMonth, attendance, moneyEntries, t.monthsShort]);

  const shareWhatsApp = () => {
    const lines = [
      `*${t.appName} - ${t.paySlip}*`,
      `${formatDateReadable(slip.start, lang)} → ${formatDateReadable(slip.end, lang)}`,
      `${t.daysWorked}: ${slip.daysWorked} | ${t.overtime}: ${slip.otHours}h`,
      `${t.totalEarned}: ${formatRupees(slip.totalEarned)}`,
      `${t.advances}: ${formatRupees(slip.advances)}`,
      `${t.paymentsInRange}: ${formatRupees(slip.payments)}`,
      `*${t.netDue}: ${formatRupees(slip.netDue)}*`,
    ].join('\n');
    window.open(`https://wa.me/?text=${encodeURIComponent(lines)}`, '_blank');
  };

  const downloadSlipPng = () => {
    const canvas = document.createElement('canvas');
    canvas.width = 900;
    canvas.height = 560 + Math.min(slip.records.length, 20) * 34;
    const ctx = canvas.getContext('2d');
    if (!ctx) return;
    ctx.fillStyle = '#FAF8F5';
    ctx.fillRect(0, 0, canvas.width, canvas.height);
    ctx.fillStyle = '#0F766E';
    ctx.fillRect(0, 0, canvas.width, 120);
    ctx.fillStyle = '#FFFFFF';
    ctx.font = 'bold 34px sans-serif';
    ctx.fillText(`${t.appName} • ${t.paySlip}`, 36, 56);
    ctx.font = '20px sans-serif';
    ctx.fillText(`${formatDateReadable(slip.start, lang)} → ${formatDateReadable(slip.end, lang)}`, 36, 94);

    let y = 170;
    const row = (lbl: string, val: string, color = '#1A1E24') => {
      ctx.fillStyle = '#334155';
      ctx.font = '22px sans-serif';
      ctx.textAlign = 'left';
      ctx.fillText(lbl, 36, y);
      ctx.fillStyle = color;
      ctx.font = 'bold 24px sans-serif';
      ctx.textAlign = 'right';
      ctx.fillText(val, canvas.width - 36, y);
      y += 38;
    };
    row(t.daysWorked, `${slip.daysWorked} (${slip.otHours}h OT)`);
    row(t.dailyEarnings, formatRupees(slip.dailyEarnings));
    row(t.overtimePay, formatRupees(slip.otPay));
    row(t.bonus, formatRupees(slip.bonus), '#15803D');
    row(t.deduction, `-${formatRupees(slip.deductions)}`, '#DC2626');
    row(t.totalEarned, formatRupees(slip.totalEarned));
    row(t.advances, `-${formatRupees(slip.advances)}`, '#D97706');
    row(t.paymentsInRange, `-${formatRupees(slip.payments)}`);
    row(t.netDue, formatRupees(slip.netDue), slip.netDue >= 0 ? '#15803D' : '#DC2626');

    const link = document.createElement('a');
    link.download = `KaamHisab_PaySlip_${slip.start}_${slip.end}.png`;
    link.href = canvas.toDataURL('image/png');
    link.click();
  };

  return (
    <div className="space-y-4">
      <div className="no-print grid grid-cols-2 gap-2 bg-stone-200/70 dark:bg-slate-800 p-1 rounded-2xl">
        <button
          onClick={() => setSubTab('slip')}
          className={`py-2.5 rounded-xl text-sm font-bold ${
            subTab === 'slip' ? 'bg-white dark:bg-slate-900 shadow-sm text-teal-800 dark:text-teal-300' : ''
          }`}
        >
          {t.paySlip}
        </button>
        <button
          onClick={() => setSubTab('summary')}
          className={`py-2.5 rounded-xl text-sm font-bold ${
            subTab === 'summary' ? 'bg-white dark:bg-slate-900 shadow-sm text-teal-800 dark:text-teal-300' : ''
          }`}
        >
          {t.summaryChart}
        </button>
      </div>

      {subTab === 'slip' ? (
        <div className="space-y-4">
          {/* Date Range Picker & Presets */}
          <div className="no-print bg-white dark:bg-slate-900 rounded-2xl p-4 border border-stone-200 dark:border-slate-800 space-y-3">
            <div className="grid grid-cols-2 gap-3">
              <div>
                <label className="block text-xs font-semibold mb-1">{t.from}</label>
                <input
                  type="date"
                  value={fromDate}
                  onChange={(e) => setFromDate(e.target.value)}
                  className="w-full px-3 py-2 rounded-xl bg-stone-100 dark:bg-slate-800 text-sm font-semibold"
                />
              </div>
              <div>
                <label className="block text-xs font-semibold mb-1">{t.to}</label>
                <input
                  type="date"
                  value={toDate}
                  onChange={(e) => setToDate(e.target.value)}
                  className="w-full px-3 py-2 rounded-xl bg-stone-100 dark:bg-slate-800 text-sm font-semibold"
                />
              </div>
            </div>
            <div className="flex flex-wrap gap-2">
              <button
                onClick={() => {
                  setFromDate(ledger.currentPeriod.startDate || monthStartIso);
                  setToDate(todayIso);
                }}
                className="px-3 py-1.5 rounded-xl bg-stone-100 dark:bg-slate-800 text-xs font-bold"
              >
                {t.presets.current}
              </button>
              {ledger.closedPeriods[0] && (
                <button
                  onClick={() => {
                    setFromDate(ledger.closedPeriods[0].startDate);
                    setToDate(ledger.closedPeriods[0].endDate);
                  }}
                  className="px-3 py-1.5 rounded-xl bg-stone-100 dark:bg-slate-800 text-xs font-bold"
                >
                  {t.presets.last}
                </button>
              )}
              <button
                onClick={() => {
                  const ld = new Date(now.getFullYear(), now.getMonth() + 1, 0).getDate();
                  setFromDate(monthStartIso);
                  setToDate(`${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}-${String(ld).padStart(2, '0')}`);
                }}
                className="px-3 py-1.5 rounded-xl bg-stone-100 dark:bg-slate-800 text-xs font-bold"
              >
                {t.presets.thisMonth}
              </button>
              <button
                onClick={() => {
                  const lm = now.getMonth() === 0 ? 11 : now.getMonth() - 1;
                  const ly = now.getMonth() === 0 ? now.getFullYear() - 1 : now.getFullYear();
                  const ld = new Date(ly, lm + 1, 0).getDate();
                  setFromDate(`${ly}-${String(lm + 1).padStart(2, '0')}-01`);
                  setToDate(`${ly}-${String(lm + 1).padStart(2, '0')}-${String(ld).padStart(2, '0')}`);
                }}
                className="px-3 py-1.5 rounded-xl bg-stone-100 dark:bg-slate-800 text-xs font-bold"
              >
                {t.presets.lastMonth}
              </button>
            </div>
          </div>

          {/* Printable Pay Slip Card */}
          <div className="bg-white dark:bg-slate-900 rounded-3xl p-5 border border-stone-200 dark:border-slate-800 space-y-3 shadow-sm">
            <h3 className="font-extrabold text-lg">
              {t.paySlip} • {formatDateReadable(slip.start, lang)} → {formatDateReadable(slip.end, lang)}
            </h3>
            <div className="space-y-2 text-sm border-t border-stone-100 dark:border-slate-800 pt-3">
              <RowLine label={t.daysWorked} value={`${slip.daysWorked} (${slip.otHours}h OT)`} />
              <RowLine label={t.avgPerDay} value={formatRupees(slip.avgPerDay)} />
              <RowLine label={t.dailyEarnings} value={formatRupees(slip.dailyEarnings)} />
              <RowLine label={t.overtimePay} value={formatRupees(slip.otPay)} />
              <RowLine label={t.bonus} value={formatRupees(slip.bonus)} cls="text-green-600" />
              <RowLine label={t.deduction} value={`-${formatRupees(slip.deductions)}`} cls="text-red-600" />
              <div className="border-t border-stone-200 dark:border-slate-700 pt-2">
                <RowLine label={t.totalEarned} value={formatRupees(slip.totalEarned)} bold />
              </div>
              <RowLine label={t.advances} value={`-${formatRupees(slip.advances)}`} cls="text-amber-600" />
              <RowLine label={t.paymentsInRange} value={`-${formatRupees(slip.payments)}`} />
            </div>

            <div
              className={`p-4 rounded-2xl flex items-center justify-between font-black text-lg ${
                slip.netDue >= -0.005
                  ? 'bg-green-100 text-green-800 dark:bg-green-950/60 dark:text-green-300'
                  : 'bg-red-100 text-red-800 dark:bg-red-950/60 dark:text-red-300'
              }`}
            >
              <span>{t.netDue}</span>
              <span>{formatRupees(slip.netDue)}</span>
            </div>

            {/* Action Buttons */}
            <div className="no-print grid grid-cols-1 sm:grid-cols-3 gap-2.5 pt-1">
              <button
                onClick={shareWhatsApp}
                className="py-3 rounded-2xl bg-green-600 hover:bg-green-700 text-white font-bold text-sm flex items-center justify-center gap-1.5"
              >
                <Share2 className="w-4 h-4" />
                {t.shareWhatsApp}
              </button>
              <button
                onClick={downloadSlipPng}
                className="py-3 rounded-2xl bg-teal-50 dark:bg-teal-900/50 text-teal-800 dark:text-teal-200 font-bold text-sm flex items-center justify-center gap-1.5"
              >
                <Download className="w-4 h-4" />
                {t.shareSlipImg}
              </button>
              <button
                onClick={() => window.print()}
                className="py-3 rounded-2xl border border-stone-300 dark:border-slate-700 font-bold text-sm flex items-center justify-center gap-1.5"
              >
                <FileText className="w-4 h-4" />
                {t.downloadPdf}
              </button>
            </div>
          </div>

          {/* Daily Breakdown List */}
          <div className="bg-white dark:bg-slate-900 rounded-2xl p-4 border border-stone-200 dark:border-slate-800 space-y-2">
            <h4 className="font-bold text-sm">{t.dailyBreakdown}</h4>
            {slip.records.length === 0 ? (
              <p className="text-sm text-stone-500">{t.noDataRange}</p>
            ) : (
              <div className="divide-y divide-stone-100 dark:divide-slate-800">
                {slip.records.map((r) => (
                  <div key={r.date} className="py-2 flex items-center justify-between text-sm">
                    <div>
                      <span className="font-semibold">{formatDateReadable(r.date, lang)}</span>{' '}
                      <span className="text-xs font-bold px-2 py-0.5 rounded-full bg-stone-100 dark:bg-slate-800">
                        {t.statuses[r.status].badge}
                      </span>
                      {r.overtimeHours > 0 && (
                        <span className="text-xs text-amber-600 font-bold ml-1.5">+{r.overtimeHours}h OT</span>
                      )}
                      {r.note && <div className="text-xs text-stone-500">{r.note}</div>}
                    </div>
                    <span className="font-extrabold text-teal-700 dark:text-teal-400">
                      {formatRupees(r.dailyEarning + r.overtimeAmount)}
                    </span>
                  </div>
                ))}
              </div>
            )}
          </div>
        </div>
      ) : (
        <div className="space-y-4">
          {/* Monthly / Yearly Switcher */}
          <div className="flex items-center justify-between gap-2">
            <div className="flex gap-2">
              <button
                onClick={() => setIsYearly(false)}
                className={`px-4 py-2 rounded-xl text-xs font-bold ${
                  !isYearly ? 'bg-teal-700 text-white' : 'bg-stone-200 dark:bg-slate-800'
                }`}
              >
                {t.monthly}
              </button>
              <button
                onClick={() => setIsYearly(true)}
                className={`px-4 py-2 rounded-xl text-xs font-bold ${
                  isYearly ? 'bg-teal-700 text-white' : 'bg-stone-200 dark:bg-slate-800'
                }`}
              >
                {t.yearly}
              </button>
            </div>
            <div className="flex items-center gap-2 font-bold">
              <button
                onClick={() => {
                  if (isYearly) setSumYear(sumYear - 1);
                  else if (sumMonth === 0) {
                    setSumYear(sumYear - 1);
                    setSumMonth(11);
                  } else setSumMonth(sumMonth - 1);
                }}
                className="p-2 rounded-xl bg-stone-200 dark:bg-slate-800"
              >
                <ChevronLeft className="w-4 h-4" />
              </button>
              <span className="text-sm">
                {isYearly ? sumYear : `${t.monthsShort[sumMonth]} ${sumYear}`}
              </span>
              <button
                onClick={() => {
                  if (isYearly) setSumYear(sumYear + 1);
                  else if (sumMonth === 11) {
                    setSumYear(sumYear + 1);
                    setSumMonth(0);
                  } else setSumMonth(sumMonth + 1);
                }}
                className="p-2 rounded-xl bg-stone-200 dark:bg-slate-800"
              >
                <ChevronRight className="w-4 h-4" />
              </button>
            </div>
          </div>

          {/* Metrics Grid */}
          <div className="grid grid-cols-3 gap-2.5">
            <div className="bg-teal-50 dark:bg-teal-950/40 p-3 rounded-2xl text-center">
              <div className="text-xs font-bold text-teal-800 dark:text-teal-300">{t.earned}</div>
              <div className="text-lg font-black text-teal-900 dark:text-teal-200">
                {formatRupees(summaryData.main.totalEarned)}
              </div>
            </div>
            <div className="bg-amber-50 dark:bg-amber-950/40 p-3 rounded-2xl text-center">
              <div className="text-xs font-bold text-amber-800 dark:text-amber-300">{t.received}</div>
              <div className="text-lg font-black text-amber-900 dark:text-amber-200">
                {formatRupees(summaryData.main.payments)}
              </div>
            </div>
            <div className="bg-green-50 dark:bg-green-950/40 p-3 rounded-2xl text-center">
              <div className="text-xs font-bold text-green-800 dark:text-green-300">{t.pendingBaaki}</div>
              <div className="text-lg font-black text-green-900 dark:text-green-200">
                {formatRupees(summaryData.main.netDue)}
              </div>
            </div>
          </div>

          {/* Bar Chart: Earned vs Received */}
          <div className="bg-white dark:bg-slate-900 rounded-2xl p-4 border border-stone-200 dark:border-slate-800 space-y-3">
            <div className="flex items-center justify-between text-xs font-bold">
              <span className="text-sm">{t.earned} vs {t.received}</span>
              <div className="flex gap-3">
                <span className="flex items-center gap-1">
                  <span className="w-2.5 h-2.5 rounded bg-teal-600 inline-block" /> {t.earned}
                </span>
                <span className="flex items-center gap-1">
                  <span className="w-2.5 h-2.5 rounded bg-amber-500 inline-block" /> {t.received}
                </span>
              </div>
            </div>
            <div className="h-44 flex items-end gap-1.5 pt-2">
              {summaryData.bars.map((b) => (
                <div key={b.label} className="flex-1 flex flex-col items-center gap-1 h-full justify-end">
                  <div className="w-full flex items-end justify-center gap-0.5 h-36">
                    <div
                      className="w-1/2 max-w-[14px] bg-teal-600 rounded-t-md transition-all"
                      style={{ height: `${Math.round((b.earned / summaryData.maxBar) * 100)}%` }}
                      title={`${t.earned}: ${formatRupees(b.earned)}`}
                    />
                    <div
                      className="w-1/2 max-w-[14px] bg-amber-500 rounded-t-md transition-all"
                      style={{ height: `${Math.round((b.received / summaryData.maxBar) * 100)}%` }}
                      title={`${t.received}: ${formatRupees(b.received)}`}
                    />
                  </div>
                  <span className="text-[10px] font-semibold text-stone-500">{b.label}</span>
                </div>
              ))}
            </div>
          </div>

          {/* Paid Leave Balance Tracker */}
          <div className="bg-white dark:bg-slate-900 rounded-2xl p-4 border border-stone-200 dark:border-slate-800 space-y-2">
            <div className="font-bold">{t.leaveBalance} ({sumYear})</div>
            <p className="text-xs text-stone-500">{t.leavesUsed(summaryData.leavesUsed, yearlyQuota)}</p>
            <div className="w-full h-3 bg-stone-200 dark:bg-slate-800 rounded-full overflow-hidden">
              <div
                className="h-full bg-blue-600 rounded-full"
                style={{ width: `${Math.min(100, (summaryData.leavesUsed / Math.max(1, yearlyQuota)) * 100)}%` }}
              />
            </div>
            <p className="text-sm font-bold text-blue-600">
              {t.leavesLeft(Math.max(0, yearlyQuota - summaryData.leavesUsed))}
            </p>
          </div>
        </div>
      )}
    </div>
  );
}

function RowLine({
  label,
  value,
  cls = '',
  bold = false,
}: {
  label: string;
  value: string;
  cls?: string;
  bold?: boolean;
}) {
  return (
    <div className="flex justify-between items-center">
      <span className={bold ? 'font-bold' : ''}>{label}</span>
      <span className={`font-bold ${cls}`}>{value}</span>
    </div>
  );
}

// ============================================================================
// 10. TAB 4: SETTINGS, REMINDER, PIN LOCK, BACKUP/RESTORE & CSV EXPORT
// ============================================================================

function SettingsTab({
  t,
  data,
  setData,
  showToast,
}: {
  t: (typeof TRANSLATIONS)[Lang];
  data: PersistedState;
  setData: React.Dispatch<React.SetStateAction<PersistedState>>;
  showToast: (m: string) => void;
}) {
  const { settings } = data;
  const [dailyRate, setDailyRate] = useState(settings.defaultDailyRate ? String(settings.defaultDailyRate) : '');
  const [otRate, setOtRate] = useState(String(settings.defaultOtRate));
  const [quota, setQuota] = useState(String(settings.yearlyLeaveQuota));
  const [pinDraft, setPinDraft] = useState('');
  const restoreInputRef = useRef<HTMLInputElement>(null);

  const downloadFile = (filename: string, content: string, mime: string) => {
    const blob = new Blob([content], { type: mime });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = filename;
    a.click();
    URL.revokeObjectURL(url);
  };

  return (
    <div className="space-y-4">
      {/* Suggested Default Rates */}
      <div className="bg-white dark:bg-slate-900 rounded-2xl p-4 border border-stone-200 dark:border-slate-800 space-y-3">
        <h3 className="font-extrabold">{t.defaultRatesTitle}</h3>
        <p className="text-xs text-stone-500">{t.defaultRatesSub}</p>
        <input
          type="number"
          value={dailyRate}
          onChange={(e) => setDailyRate(e.target.value)}
          placeholder={t.defaultDailyLabel}
          className="w-full px-3.5 py-2.5 rounded-xl bg-stone-100 dark:bg-slate-800 font-semibold"
        />
        <div className="grid grid-cols-2 gap-2.5">
          <div>
            <label className="block text-xs font-semibold mb-1">{t.defaultOtLabel}</label>
            <input
              type="number"
              value={otRate}
              onChange={(e) => setOtRate(e.target.value)}
              className="w-full px-3.5 py-2.5 rounded-xl bg-stone-100 dark:bg-slate-800 font-semibold"
            />
          </div>
          <div>
            <label className="block text-xs font-semibold mb-1">{t.yearlyQuotaLabel}</label>
            <input
              type="number"
              value={quota}
              onChange={(e) => setQuota(e.target.value)}
              className="w-full px-3.5 py-2.5 rounded-xl bg-stone-100 dark:bg-slate-800 font-semibold"
            />
          </div>
        </div>
        <button
          onClick={() => {
            setData((p) => ({
              ...p,
              settings: {
                ...p.settings,
                defaultDailyRate: Math.max(0, Number(dailyRate) || 0),
                defaultOtRate: Math.max(0, Number(otRate) || 100),
                yearlyLeaveQuota: Math.max(1, Number(quota) || 12),
              },
            }));
            showToast(t.save);
          }}
          className="w-full py-3 rounded-2xl bg-teal-700 text-white font-bold"
        >
          {t.save}
        </button>
      </div>

      {/* Daily Browser Notification Reminder */}
      <div className="bg-white dark:bg-slate-900 rounded-2xl p-4 border border-stone-200 dark:border-slate-800 space-y-3">
        <div className="flex items-center justify-between">
          <span className="font-extrabold">{t.reminderTitle}</span>
          <input
            type="checkbox"
            checked={settings.reminderEnabled}
            onChange={async (e) => {
              const want = e.target.checked;
              if (want && typeof Notification !== 'undefined' && Notification.permission !== 'granted') {
                await Notification.requestPermission();
              }
              setData((p) => ({
                ...p,
                settings: { ...p.settings, reminderEnabled: want },
              }));
            }}
            className="w-5 h-5 accent-teal-700"
          />
        </div>
        <div className="flex gap-2">
          <input
            type="time"
            value={settings.reminderTime}
            onChange={(e) =>
              setData((p) => ({
                ...p,
                settings: { ...p.settings, reminderTime: e.target.value },
              }))
            }
            className="flex-1 px-3 py-2 rounded-xl bg-stone-100 dark:bg-slate-800 font-semibold"
          />
          <button
            onClick={async () => {
              if (typeof Notification !== 'undefined') {
                if (Notification.permission !== 'granted') await Notification.requestPermission();
                if (Notification.permission === 'granted') {
                  new Notification(t.appName, { body: t.reminderBody });
                }
              }
              showToast(t.reminderBody);
            }}
            className="px-4 py-2 rounded-xl bg-amber-100 dark:bg-amber-900/50 text-amber-900 dark:text-amber-200 font-bold text-xs"
          >
            {t.testReminder}
          </button>
        </div>
      </div>

      {/* 4-Digit PIN Lock */}
      <div className="bg-white dark:bg-slate-900 rounded-2xl p-4 border border-stone-200 dark:border-slate-800 space-y-3">
        <div className="flex items-center justify-between">
          <span className="font-extrabold">{t.pinTitle}</span>
          {settings.pinEnabled && (
            <button
              onClick={() =>
                setData((p) => ({
                  ...p,
                  settings: { ...p.settings, pinEnabled: false, pinCode: '' },
                }))
              }
              className="text-xs font-bold text-red-600"
            >
              {t.clear}
            </button>
          )}
        </div>
        <div className="flex gap-2">
          <input
            type="password"
            maxLength={4}
            value={pinDraft}
            onChange={(e) => setPinDraft(e.target.value.replace(/\D/g, '').slice(0, 4))}
            placeholder={t.setPinPlaceholder}
            className="flex-1 px-3 py-2.5 rounded-xl bg-stone-100 dark:bg-slate-800 font-bold"
          />
          <button
            disabled={pinDraft.length !== 4}
            onClick={() => {
              setData((p) => ({
                ...p,
                settings: { ...p.settings, pinEnabled: true, pinCode: pinDraft },
              }));
              setPinDraft('');
              showToast(t.save);
            }}
            className="px-4 py-2.5 rounded-xl bg-teal-700 text-white font-bold text-sm disabled:opacity-40"
          >
            {t.save}
          </button>
        </div>
      </div>

      {/* Backup, Restore & CSV Export */}
      <div className="bg-white dark:bg-slate-900 rounded-2xl p-4 border border-stone-200 dark:border-slate-800 space-y-3">
        <h3 className="font-extrabold">{t.backupTitle}</h3>
        <div className="grid grid-cols-2 gap-2.5">
          <button
            onClick={() =>
              downloadFile(
                `KaamHisab_Backup_${toIsoDate(new Date())}.json`,
                JSON.stringify(data, null, 2),
                'application/json',
              )
            }
            className="py-3 rounded-2xl bg-teal-700 text-white font-bold text-sm flex items-center justify-center gap-1.5"
          >
            <Download className="w-4 h-4" />
            {t.backupJson}
          </button>
          <button
            onClick={() => restoreInputRef.current?.click()}
            className="py-3 rounded-2xl border border-stone-300 dark:border-slate-700 font-bold text-sm flex items-center justify-center gap-1.5"
          >
            <Upload className="w-4 h-4" />
            {t.restoreJson}
          </button>
          <input
            ref={restoreInputRef}
            type="file"
            accept=".json,application/json"
            className="hidden"
            onChange={(e) => {
              const file = e.target.files?.[0];
              if (!file) return;
              const reader = new FileReader();
              reader.onload = () => {
                try {
                  const parsed = JSON.parse(String(reader.result));
                  if (parsed && typeof parsed === 'object' && parsed.attendance) {
                    setData({
                      attendance: parsed.attendance || {},
                      moneyEntries: Array.isArray(parsed.moneyEntries) ? parsed.moneyEntries : [],
                      settings: { ...DEFAULT_SETTINGS, ...(parsed.settings || {}) },
                    });
                    showToast(t.restoredOk);
                  } else showToast(t.restoreErr);
                } catch {
                  showToast(t.restoreErr);
                }
              };
              reader.readAsText(file);
            }}
          />
        </div>

        <button
          onClick={() => {
            const lines = ['RecordType,Date,StatusOrType,Mode,DailyAmount,OTHours,OTPay,TotalAmount,NoteOrReason'];
            Object.values(data.attendance)
              .sort((a, b) => a.date.localeCompare(b.date))
              .forEach((a) => {
                lines.push(
                  `ATTENDANCE,${a.date},${a.status},${a.earningMode},${a.dailyEarning},${a.overtimeHours},${a.overtimeAmount},${a.dailyEarning + a.overtimeAmount},"${(a.note || '').replace(/"/g, '""')}"`,
                );
              });
            data.moneyEntries.forEach((m) => {
              lines.push(
                `MONEY,${m.date},${m.type},,,,,${m.amount},"${(m.reason || '').replace(/"/g, '""')}"`,
              );
            });
            downloadFile(`KaamHisab_Export_${toIsoDate(new Date())}.csv`, lines.join('\n'), 'text/csv');
          }}
          className="w-full py-3 rounded-2xl border border-stone-300 dark:border-slate-700 font-bold text-sm flex items-center justify-center gap-1.5"
        >
          <FileSpreadsheet className="w-4 h-4" />
          {t.exportCsv}
        </button>
      </div>
    </div>
  );
}
