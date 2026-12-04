/*
 * Progressive enhancements for the Meridian Identity Portal. Every page works without this
 * script; it adds accessible tabs, copy buttons, dismissible panels and menu behaviour.
 */
"use strict";

const COPY_FEEDBACK_MS = 1800;
const DISMISSED_KEY_PREFIX = "meridian.dismissed.";

/** Wires up ARIA tabs: click and arrow-key navigation between tab panels. */
function initialiseTabs(container) {
  const tabs = Array.from(container.querySelectorAll("[role='tab']"));
  const panels = tabs.map((tab) => document.getElementById(tab.getAttribute("aria-controls")));

  const selectTab = (index, shouldFocus) => {
    tabs.forEach((tab, tabIndex) => {
      const isSelected = tabIndex === index;
      tab.setAttribute("aria-selected", String(isSelected));
      tab.tabIndex = isSelected ? 0 : -1;
      panels[tabIndex].hidden = !isSelected;
    });
    if (shouldFocus) {
      tabs[index].focus();
    }
  };

  tabs.forEach((tab, index) => {
    tab.addEventListener("click", () => selectTab(index, false));
    tab.addEventListener("keydown", (event) => {
      const lastIndex = tabs.length - 1;
      const targets = {
        ArrowRight: index === lastIndex ? 0 : index + 1,
        ArrowLeft: index === 0 ? lastIndex : index - 1,
        Home: 0,
        End: lastIndex,
      };
      if (event.key in targets) {
        event.preventDefault();
        selectTab(targets[event.key], true);
      }
    });
  });

  selectTab(0, false);
}

/** Copies the text of the element named by data-copy-target, with brief visual feedback. */
async function copyFromTarget(button) {
  const target = document.getElementById(button.dataset.copyTarget);
  const label = button.querySelector("[data-copy-label]");
  if (!target || !navigator.clipboard) {
    return;
  }
  try {
    await navigator.clipboard.writeText(target.textContent.trim());
    if (label) {
      const originalText = label.textContent;
      label.textContent = "Copied";
      setTimeout(() => {
        label.textContent = originalText;
      }, COPY_FEEDBACK_MS);
    }
  } catch (error) {
    console.error("Could not copy to the clipboard", error);
    if (label) {
      label.textContent = "Copy failed";
    }
  }
}

/** Hides an element for the rest of the browser session when its close button is used. */
function initialiseDismissible(element) {
  const storageKey = DISMISSED_KEY_PREFIX + element.dataset.dismissible;
  if (sessionStorage.getItem(storageKey)) {
    element.hidden = true;
    return;
  }
  element.hidden = false;
  element.querySelector("[data-dismiss]")?.addEventListener("click", () => {
    element.hidden = true;
    sessionStorage.setItem(storageKey, "true");
  });
}

/** Colours the header, payload and signature segments of an encoded JWT. */
function colouriseJwt(element) {
  const segments = element.textContent.trim().split(".");
  const classes = ["jwt-header", "jwt-payload", "jwt-signature"];
  if (segments.length !== classes.length) {
    return;
  }
  element.replaceChildren(
    ...segments.flatMap((segment, index) => {
      const span = document.createElement("span");
      span.className = classes[index];
      span.textContent = segment;
      return index < segments.length - 1 ? [span, document.createTextNode(".")] : [span];
    }),
  );
}

/** Closes the user menu on Escape or when clicking elsewhere. */
function initialiseUserMenu(menu) {
  document.addEventListener("click", (event) => {
    if (menu.open && !menu.contains(event.target)) {
      menu.open = false;
    }
  });
  menu.addEventListener("keydown", (event) => {
    if (event.key === "Escape" && menu.open) {
      menu.open = false;
      menu.querySelector("summary").focus();
    }
  });
}

/** Removes one-off query flags (such as ?signedOut) so a refresh does not repeat the message. */
function clearOneOffQueryFlags() {
  const url = new URL(window.location.href);
  if (url.searchParams.has("signedOut")) {
    url.searchParams.delete("signedOut");
    history.replaceState(null, "", url.pathname + url.search + url.hash);
  }
}

document.addEventListener("DOMContentLoaded", () => {
  document.querySelectorAll("[data-tabs]").forEach(initialiseTabs);
  document.querySelectorAll("[data-copy-target]").forEach((button) => {
    button.addEventListener("click", () => copyFromTarget(button));
  });
  document.querySelectorAll("[data-dismissible]").forEach(initialiseDismissible);
  document.querySelectorAll("[data-jwt]").forEach(colouriseJwt);
  document.querySelectorAll(".user-menu").forEach(initialiseUserMenu);
  document.querySelectorAll("[data-close-banner]").forEach((button) => {
    button.addEventListener("click", () => button.closest(".banner")?.remove());
  });
  clearOneOffQueryFlags();
});
