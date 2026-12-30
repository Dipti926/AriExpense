(() => {
  const prefersReducedMotion = window.matchMedia("(prefers-reduced-motion: reduce)").matches;

  // 1. Sticky frosted header state
  const header = document.getElementById("site-header");
  const syncHeader = () => {
    if (!header) return;
    header.classList.toggle("is-scrolled", window.scrollY > 18);
  };
  syncHeader();
  window.addEventListener("scroll", syncHeader, { passive: true });

  // 2. Mobile menu drawer
  const menuToggle = document.getElementById("menu-toggle");
  const mobileMenu = document.getElementById("mobile-menu");
  if (menuToggle && mobileMenu) {
    menuToggle.addEventListener("click", () => {
      const open = !mobileMenu.hidden;
      mobileMenu.hidden = open;
      menuToggle.setAttribute("aria-expanded", String(!open));
    });
    mobileMenu.querySelectorAll("a").forEach((link) => {
      link.addEventListener("click", () => {
        mobileMenu.hidden = true;
        menuToggle.setAttribute("aria-expanded", "false");
      });
    });
  }

  // 3. Interactive Hero 3-Phone Cluster (click to bring forward + gentle desktop tilt)
  const cluster = document.getElementById("hero-cluster");
  const phones = cluster ? Array.from(cluster.querySelectorAll(".cluster-phone")) : [];

  phones.forEach((phone) => {
    phone.addEventListener("click", () => {
      const currentPos = phone.getAttribute("data-pos");
      if (currentPos === "center") return;

      const centerPhone = phones.find((p) => p.getAttribute("data-pos") === "center");
      if (centerPhone) {
        centerPhone.setAttribute("data-pos", currentPos);
        centerPhone.classList.remove("is-front");
        centerPhone.style.removeProperty("--rx");
        centerPhone.style.removeProperty("--ry");
        centerPhone.style.removeProperty("--tx");
        centerPhone.style.removeProperty("--ty");
      }
      phone.setAttribute("data-pos", "center");
      phone.classList.add("is-front");
    });
  });

  if (cluster && !prefersReducedMotion && window.matchMedia("(pointer: fine)").matches) {
    cluster.addEventListener("pointermove", (e) => {
      const front = cluster.querySelector('.cluster-phone[data-pos="center"]');
      if (!front) return;
      const rect = cluster.getBoundingClientRect();
      const nx = (e.clientX - rect.left) / rect.width - 0.5;
      const ny = (e.clientY - rect.top) / rect.height - 0.5;
      front.style.setProperty("--ry", `${(nx * 9).toFixed(2)}deg`);
      front.style.setProperty("--rx", `${(-ny * 7).toFixed(2)}deg`);
      front.style.setProperty("--tx", `${(nx * 10).toFixed(1)}px`);
      front.style.setProperty("--ty", `${(ny * 8).toFixed(1)}px`);
    });

    cluster.addEventListener("pointerleave", () => {
      const front = cluster.querySelector('.cluster-phone[data-pos="center"]');
      if (!front) return;
      front.style.setProperty("--ry", "0deg");
      front.style.setProperty("--rx", "0deg");
      front.style.setProperty("--tx", "0px");
      front.style.setProperty("--ty", "0px");
    });
  }

  // 4. Interactive 4-Screen Explorer
  const screenData = {
    budgets: {
      img: "assets/mockup-budgets.png",
      alt: "AriExpense Budgets and Expense Breakdown screen",
      tag: "Budgets & Analytics",
      title: "Overspend warnings before the month slips away.",
      desc: "The gradient-header Budget hero card tracks real-time monthly outflow against your cap, plots a floating <code>Today</code> pace marker, and breaks spending down into an interactive donut chart with category pills.",
      bullets: [
        "Real-time <code>en-IN</code> rupee grouping (<code>₹43,372</code> / <code>₹43.4K</code>)",
        "Tap any category pill or slice to inspect exact percentages",
        "Cycle range, remaining days &amp; overspend delta at a glance",
        "Pairs with the free <strong>All Spending Summary</strong> Current &amp; History views",
      ],
    },
    wealth: {
      img: "assets/mockup-wealth.png",
      alt: "AriExpense Wealth and Net Worth screen",
      tag: "Wealth & Net Worth",
      title: "See every asset and liability under one clear roof.",
      desc: "Track liquid savings, fixed deposits, mutual funds, stocks, debt funds, and crypto alongside liabilities — with an expressive Assets vs. Liabilities bar and period deltas right on every tile.",
      bullets: [
        "Stacked Assets vs. Liabilities summary (<code>₹5.25 L</code> vs. <code>₹20K</code>)",
        "Live tile deltas for cash flow changes (<code>+₹20.7K</code>, <code>-₹6K</code>, <code>+₹1K</code>)",
        "Monthly net worth snapshots synced directly to Google Drive",
        "Feeds the configurable home-screen Glance <strong>Net Worth Widget</strong>",
      ],
    },
    "more-hub": {
      img: "assets/mockup-more-hub.png",
      alt: "AriExpense More Hub with frosted glass navigation bar",
      tag: "More Hub & Frosted Glass",
      title: "Nine dedicated finance tools gliding behind real glass.",
      desc: "The redesigned <strong>More Hub</strong> anchors every deep tool behind crisp <code>24dp</code> tonal cards, scrolling edge-to-edge beneath a dynamic wallpaper-tinted <strong>Haze</strong> frosted-glass navigation pill.",
      bullets: [
        "Calendar, Activity Log, Subscriptions, Scheduled, Goals &amp; Loans",
        "Accounts, Budgets &amp; drag-to-reorder <strong>Edit, Delete, and Reorder Data</strong>",
        "Real <code>RenderEffect</code> blur on Android 12+ with translucent fallback on 8–11",
        "One-tap <strong>Sync Now</strong> &amp; quick jump to Settings &amp; All Spending Summary",
      ],
    },
    "settings-sync": {
      img: "assets/mockup-settings-sync.png",
      alt: "AriExpense Settings screen with Google Account and Cloud Sync card",
      tag: "Settings & Google Cloud Sync",
      title: "Deep personalization backed by private Drive sync.",
      desc: "Every switch and selector is wired to typed Jetpack DataStore and reflected instantly without restarting the app — topped by your signed-in Google Account card for effortless backup and restore.",
      bullets: [
        "5 focused sub-screens: General, Theme &amp; Style, Transactions, Localization, Import/Export",
        "Google Drive API v3 (<code>drive.file</code>) backup to <code>AriExpense Backups</code>",
        "Biometric lock, AMOLED mode, 6 accent palettes &amp; per-app languages",
        "CSV, Google Sheets, Cashew <code>.sql</code> &amp; full JSON portability tools",
      ],
    },
  };

  const tabs = Array.from(document.querySelectorAll(".explorer-tab"));
  const panel = document.getElementById("explorer-panel");
  const imgEl = document.getElementById("explorer-img");
  const detailsEl = document.getElementById("explorer-details");
  const tagEl = document.getElementById("detail-tag");
  const titleEl = document.getElementById("detail-title");
  const descEl = document.getElementById("detail-desc");
  const listEl = document.getElementById("detail-list");
  let swapTimer = null;

  function activateScreen(key) {
    const info = screenData[key];
    if (!info || !imgEl || !detailsEl) return;

    tabs.forEach((tab) => {
      const active = tab.dataset.screen === key;
      tab.classList.toggle("is-active", active);
      tab.setAttribute("aria-selected", String(active));
      if (active && panel) {
        panel.setAttribute("aria-labelledby", tab.id);
      }
    });

    if (prefersReducedMotion) {
      imgEl.src = info.img;
      imgEl.alt = info.alt;
      tagEl.textContent = info.tag;
      titleEl.textContent = info.title;
      descEl.innerHTML = info.desc;
      listEl.innerHTML = info.bullets.map((b) => `<li>${b}</li>`).join("");
      return;
    }

    if (swapTimer) clearTimeout(swapTimer);
    imgEl.classList.add("is-swapping");
    detailsEl.classList.add("is-swapping");
    swapTimer = setTimeout(() => {
      imgEl.src = info.img;
      imgEl.alt = info.alt;
      tagEl.textContent = info.tag;
      titleEl.textContent = info.title;
      descEl.innerHTML = info.desc;
      listEl.innerHTML = info.bullets.map((b) => `<li>${b}</li>`).join("");
      imgEl.classList.remove("is-swapping");
      detailsEl.classList.remove("is-swapping");
    }, 170);
  }

  tabs.forEach((tab, idx) => {
    tab.addEventListener("click", () => activateScreen(tab.dataset.screen));
    tab.addEventListener("keydown", (e) => {
      if (e.key === "ArrowDown" || e.key === "ArrowRight") {
        e.preventDefault();
        const next = tabs[(idx + 1) % tabs.length];
        next.focus();
        activateScreen(next.dataset.screen);
      } else if (e.key === "ArrowUp" || e.key === "ArrowLeft") {
        e.preventDefault();
        const prev = tabs[(idx - 1 + tabs.length) % tabs.length];
        prev.focus();
        activateScreen(prev.dataset.screen);
      }
    });
  });

  // 5. Scroll reveal observer
  const reveals = document.querySelectorAll(".reveal");
  if (!prefersReducedMotion && "IntersectionObserver" in window) {
    const observer = new IntersectionObserver(
      (entries) => {
        entries.forEach((entry) => {
          if (entry.isIntersecting) {
            entry.target.classList.add("is-visible");
            observer.unobserve(entry.target);
          }
        });
      },
      { threshold: 0.14 }
    );
    reveals.forEach((el) => observer.observe(el));
  } else {
    reveals.forEach((el) => el.classList.add("is-visible"));
  }

  // 6. Copy SHA-1 fingerprint helper
  const copyBtn = document.getElementById("copy-sha");
  const shaEl = document.getElementById("sha-value");
  if (copyBtn && shaEl && navigator.clipboard) {
    copyBtn.addEventListener("click", async () => {
      try {
        await navigator.clipboard.writeText(shaEl.textContent.trim());
        const prev = copyBtn.textContent;
        copyBtn.textContent = "Copied";
        setTimeout(() => {
          copyBtn.textContent = prev;
        }, 1600);
      } catch {
        copyBtn.textContent = "Select manually";
      }
    });
  }
})();
