export const name = (p) => (p ? p.firstName + " " + p.lastName : "Unknown");
export const date = (zone, now = new Date()) =>
  new Intl.DateTimeFormat("sv-SE", { timeZone: zone }).format(now);
export const shift = (day, n) => new Date(Date.parse(day) + 86400000 * n).toISOString().slice(0, 10);
export const days = (l) => 1 + (Date.parse(l.endDate) - Date.parse(l.startDate)) / 86400000;
export const covers = (l, d) => l.status === "APPROVED" && l.startDate <= d && l.endDate >= d;
export const balance = (leaves, policy, day) =>
  Object.fromEntries(
    ["Casual", "Sick", "Earned"].map((k) => [
      k,
      policy[k.toLowerCase()] -
        leaves
          .filter(
            (l) => l.category === k && l.status === "APPROVED" && l.startDate.slice(0, 4) === day.slice(0, 4),
          )
          .reduce((a, l) => a + days(l), 0),
    ]),
  );
export const csv = (rows) =>
  [Object.keys(rows[0]), ...rows.map(Object.values)]
    .map((row) =>
      row
        .map(
          (x) =>
            '"' +
            String(x ?? "")
              .replace(/^([\s]*[=+@-])/, "'$1")
              .replaceAll('"', '""') +
            '"',
        )
        .join(","),
    )
    .join("\r\n");
export function preview(role) {
  const policy = {
    organization: "Fern Studio",
    zone: "Asia/Kolkata",
    cutoff: "09:30",
    casual: 12,
    sick: 10,
    earned: 15,
  };
  const today = date(policy.zone);
  const depts = ["Engineering", "Design", "Finance", "People", "Marketing"].map((name, i) => ({
    name,
    id: i + 1,
  }));
  const people = [
    "Maya Rao",
    "Neil Shah",
    "Mira Thomas",
    "Anya Das",
    "Liam Chen",
    "Nisha Roy",
    "Kabir Jain",
    "Meera Iyer",
    "Omar Ali",
    "Priya Sen",
    "Emma Rose",
    "Tara Sharma",
    "Hari Nair",
    "Ira Kim",
    "Ravi Shah",
    "Aya Lim",
    "Luca Rossi",
    "Alex Young",
  ].map((full, i) => {
    const [firstName, lastName] = full.split(" "),
      d = depts[(i % 7) % 5];
    return {
      id: i + 1,
      firstName,
      lastName,
      employeeCode: "EMP-" + String(i + 1).padStart(5, "0"),
      email: firstName.toLowerCase() + "@example.test",
      jobTitle: ["Engineer", "Designer", "Analyst", "Recruiter", "Strategist"][d.id - 1],
      departmentId: d.id,
      departmentName: d.name,
      salary: 62000 + i * 1500,
      joiningDate: shift(today, -185 + i * 10),
      active: i !== 15,
      managerId: i ? 1 : null,
    };
  });
  const leaves = [1, 3, 6, 8, 11, 1, 9].map((employeeId, i) => ({
    id: i + 1,
    employeeId,
    employeeName: name(people[employeeId - 1]),
    category: ["Casual", "Sick", "Earned"][i % 3],
    reason: ["Family visit", "Recovery", "Vacation"][i % 3],
    startDate: shift(today, [5, -1, 4, 7, 3, -17, 12][i]),
    endDate: shift(today, [7, 1, 6, 9, 8, -16, 13][i]),
    status: ["APPROVED", "APPROVED", "PENDING", "PENDING", "PENDING", "APPROVED", "PENDING"][i],
  }));
  const punches = people.flatMap((p, i) =>
    Array.from({ length: 30 }, (_, j) => {
      const work_day = shift(today, -j),
        arrived = Date.parse(work_day + "T03:30Z") + (i % 3) * 1200000;
      return {
        work_day,
        employee_id: p.id,
        arrived,
        departed: j ? arrived + 28800000 : null,
        late: i % 3 === 2,
      };
    }).filter(
      (x, j) =>
        p.active &&
        p.joiningDate <= x.work_day &&
        (i + j) % 7 !== 4 &&
        !leaves.some((l) => l.employeeId === p.id && covers(l, x.work_day)),
    ),
  );
  const own = role === "EMPLOYEE";
  return {
    policy,
    people: own ? people.slice(0, 1) : people,
    depts,
    leaves: own ? leaves.filter((l) => l.employeeId === 1) : leaves,
    punches: own ? punches.filter((x) => x.employee_id === 1) : punches,
    accounts: [],
    notices: [
      {
        id: 1,
        body: own ? "Your casual leave was approved." : "Four leave requests need review.",
        created: Date.now() - 3600000,
      },
    ],
    events: ["Approved leave #1", "Updated employee #8", "Added employee #18"].map((action_name, i) => ({
      id: i,
      action_name,
      actor: "admin",
      happened: Date.now() - 3600000 * (i + 1),
    })),
  };
}
