/*
 * Python Pocket: glue between mdBook's generated pages and the Android shell.
 *
 * mdBook only knows how to run Rust blocks. This script gives every Python
 * block its own Run button, talks to the native bridge, and renders the output
 * underneath the block. In a regular browser the bridge is absent and the
 * script is a no-op apart from reading progress being skipped.
 */
(function () {
  "use strict";

  var bridge = window.PythonPocket;
  var hasBridge = !!(bridge && typeof bridge.runSnippet === "function");

  document.documentElement.setAttribute("data-pocket", hasBridge ? "native" : "web");

  // ---------------------------------------------------------------------
  // Snippet execution
  // ---------------------------------------------------------------------

  var pending = new Map();
  var sequence = 0;

  function button(label) {
    var element = document.createElement("button");
    element.type = "button";
    element.textContent = label;
    return element;
  }

  function codeOf(pre) {
    var editor = pre.querySelector(".pocket-editor");
    if (editor) {
      return editor.value;
    }
    var code = pre.querySelector("code");
    return code ? code.textContent || "" : "";
  }

  // ---------------------------------------------------------------------
  // In-place editing
  //
  // The full playground is the right place for multi-file work, but most
  // tweaks are one number or one line. Editing here keeps the reader on the
  // page: the block turns into a textarea, Run reads the textarea, and the
  // original text is kept so Reset can restore it.
  // ---------------------------------------------------------------------

  function autosize(editor) {
    var lines = editor.value.split("\n").length;
    editor.rows = Math.min(40, Math.max(3, lines + 1));
  }

  function isEditing(pre) {
    return !!pre.querySelector(".pocket-editor");
  }

  /**
   * Keeps the toolbar in sync with the block. The toolbar is inserted just
   * before the `pre`, so it is reachable without another lookup table.
   */
  function refreshToolbar(pre) {
    var toolbar = pre.previousElementSibling;
    if (!toolbar || !toolbar.classList.contains("pocket-toolbar")) {
      return;
    }
    var edited = pre.classList.contains("pocket-edited");
    var editing = isEditing(pre);
    var editButton = toolbar.querySelector("[data-action='edit']");
    var resetButton = toolbar.querySelector("[data-action='reset']");
    if (editButton) {
      editButton.textContent = editing ? "Done" : "Edit";
    }
    if (resetButton) {
      resetButton.hidden = !editing && !edited;
    }
  }

  function startEditing(pre) {
    if (isEditing(pre)) {
      return;
    }
    var code = pre.querySelector("code");
    if (!code) {
      return;
    }

    if (typeof pre.pocketOriginal !== "string") {
      pre.pocketOriginal = code.textContent || "";
    }

    var editor = document.createElement("textarea");
    editor.className = "pocket-editor";
    editor.value = code.textContent || "";
    editor.spellcheck = false;
    editor.setAttribute("autocapitalize", "off");
    editor.setAttribute("autocomplete", "off");
    editor.setAttribute("autocorrect", "off");
    editor.setAttribute("wrap", "off");
    editor.addEventListener("input", function () {
      autosize(editor);
    });
    editor.addEventListener("keydown", function (event) {
      if ((event.ctrlKey || event.metaKey) && event.key === "Enter") {
        event.preventDefault();
        var runButton = pre.pocketRunButton;
        if (runButton) {
          runButton.click();
        }
      }
    });

    pre.pocketCode = code;
    code.hidden = true;
    pre.appendChild(editor);
    pre.classList.add("pocket-editing");
    autosize(editor);
    editor.focus();
    refreshToolbar(pre);
  }

  function stopEditing(pre) {
    var editor = pre.querySelector(".pocket-editor");
    if (!editor) {
      return;
    }
    var value = editor.value;
    editor.remove();
    pre.classList.remove("pocket-editing");

    var code = pre.pocketCode || pre.querySelector("code");
    if (code) {
      code.hidden = false;
      if (value !== pre.pocketOriginal) {
        // The highlighted spans are gone once the text is replaced, so the
        // edited block shows plain text until the chapter is reloaded.
        code.textContent = value;
        pre.classList.add("pocket-edited");
      }
    }
    pre.pocketCode = null;
    refreshToolbar(pre);
  }

  function resetBlock(pre) {
    if (typeof pre.pocketOriginal !== "string") {
      return;
    }
    var code = pre.querySelector("code");
    if (!code) {
      return;
    }
    stopEditing(pre);
    code.textContent = pre.pocketOriginal;
    pre.classList.remove("pocket-edited");
    delete pre.pocketOriginal;
    refreshToolbar(pre);
  }

  function isRunnable(pre) {
    var code = pre.querySelector("code");
    if (!code) {
      return false;
    }
    var classes = " " + (code.className || "") + " ";
    if (classes.indexOf("language-python") === -1) {
      return false;
    }
    return !/\b(no_run|ignore|text|bash|console)\b/.test(classes);
  }

  function ensureOutput(pre) {
    var next = pre.nextElementSibling;
    if (next && next.classList && next.classList.contains("pocket-output")) {
      return next;
    }
    var output = document.createElement("div");
    output.className = "pocket-output";
    pre.parentNode.insertBefore(output, pre.nextSibling);
    return output;
  }

  function setOutput(output, text, kind) {
    output.className = "pocket-output " + (kind || "");
    output.textContent = text;
  }

  function finish(id, body) {
    var entry = pending.get(id);
    if (!entry) {
      return;
    }
    pending.delete(id);

    entry.button.disabled = false;
    entry.button.textContent = "Run";

    var stdout = typeof body.stdout === "string" ? body.stdout : "";
    var stderr = typeof body.stderr === "string" ? body.stderr : "";
    var parts = [];
    if (stdout.trim() !== "") {
      parts.push(stdout.replace(/\s+$/, ""));
    }
    if (stderr.trim() !== "") {
      parts.push(stderr.replace(/\s+$/, ""));
    }
    var text = parts.join("\n");

    if (body.success) {
      setOutput(entry.output, text || "(no output)", text ? "ok" : "ok pending");
    } else {
      setOutput(entry.output, text || "The program could not be run.", "fail");
    }
  }

  /**
   * Called from Kotlin once a run finishes. `payload` is the JSON body the
   * native executor returns (`success`, `stdout`, `stderr`, `exitDetail`).
   */
  window.__pocketResolve = function (id, payload) {
    try {
      finish(id, JSON.parse(payload));
    } catch (error) {
      finish(id, { success: false, stderr: String(error) });
    }
  };

  function runBlock(pre, runButton) {
    if (!hasBridge) {
      return;
    }
    var code = codeOf(pre);
    if (!code.trim()) {
      return;
    }

    runButton.disabled = true;
    runButton.textContent = "Running…";

    var output = ensureOutput(pre);
    setOutput(output, "Running…", "pending");

    var id = "p" + ++sequence;
    pending.set(id, { button: runButton, output: output });

    try {
      bridge.runSnippet(id, JSON.stringify({ code: code }));
    } catch (error) {
      pending.delete(id);
      runButton.disabled = false;
      runButton.textContent = "Run";
      setOutput(output, String(error), "fail");
      return;
    }

    // The native side has a 30 s timeout; this is only a last-resort guard so
    // a lost callback cannot leave a button stuck on "Running…".
    window.setTimeout(function () {
      if (pending.has(id)) {
        finish(id, { success: false, stderr: "The run did not answer in time." });
      }
    }, 45000);
  }

  function addToolbar(pre) {
    if (pre.dataset.pocketReady === "1") {
      return;
    }
    pre.dataset.pocketReady = "1";
    pre.classList.add("has-toolbar");

    var toolbar = document.createElement("div");
    toolbar.className = "pocket-toolbar";

    var runButton = button("Run");
    runButton.addEventListener("click", function (event) {
      event.preventDefault();
      runBlock(pre, runButton);
    });
    toolbar.appendChild(runButton);

    var editButton = button("Edit");
    editButton.dataset.action = "edit";
    editButton.title = "Edit this example in place";
    editButton.addEventListener("click", function (event) {
      event.preventDefault();
      if (isEditing(pre)) {
        stopEditing(pre);
      } else {
        startEditing(pre);
      }
    });
    toolbar.appendChild(editButton);

    var resetButton = button("Reset");
    resetButton.dataset.action = "reset";
    resetButton.title = "Restore the original example";
    resetButton.hidden = true;
    resetButton.addEventListener("click", function (event) {
      event.preventDefault();
      resetBlock(pre);
    });
    toolbar.appendChild(resetButton);

    var playgroundButton = button("Playground");
    playgroundButton.title = "Open this example in the full playground";
    playgroundButton.hidden = !(hasBridge && typeof bridge.openPlayground === "function");
    playgroundButton.addEventListener("click", function (event) {
      event.preventDefault();
      try {
        bridge.openPlayground(codeOf(pre));
      } catch (ignored) {
        /* The reader can still copy the code. */
      }
    });
    toolbar.appendChild(playgroundButton);

    pre.parentNode.insertBefore(toolbar, pre);
    refreshToolbar(pre);
  }

  function decorateBlocks() {
    var blocks = document.querySelectorAll("pre > code.language-python");
    blocks.forEach(function (code) {
      var pre = code.parentElement;
      if (!pre || !isRunnable(pre)) {
        return;
      }
      addToolbar(pre);
    });
  }

  if (document.readyState === "loading") {
    document.addEventListener("DOMContentLoaded", decorateBlocks);
  }
  window.addEventListener("load", decorateBlocks);
  window.setTimeout(decorateBlocks, 600);
  window.setTimeout(decorateBlocks, 2000);

  // ---------------------------------------------------------------------
  // Diagnostics
  // ---------------------------------------------------------------------

  if (hasBridge && typeof bridge.log === "function") {
    window.addEventListener("error", function (event) {
      try {
        bridge.log(
          "error",
          (event.message || "error") +
            " @" +
            (event.filename || "?") +
            ":" +
            (event.lineno || 0) +
            (event.error && event.error.stack ? " | " + event.error.stack : ""),
        );
      } catch (ignored) {
        /* Logging must never break the page. */
      }
    });

    window.addEventListener("unhandledrejection", function (event) {
      try {
        var reason = event.reason;
        bridge.log(
          "rejection",
          reason && reason.stack ? reason.stack : String(reason),
        );
      } catch (ignored) {
        /* same */
      }
    });
  }

  // ---------------------------------------------------------------------
  // Reading progress
  // ---------------------------------------------------------------------

  function documentHeight() {
    return Math.max(
      document.body ? document.body.scrollHeight : 0,
      document.documentElement ? document.documentElement.scrollHeight : 0,
    );
  }

  function currentProgress() {
    var max = documentHeight() - window.innerHeight;
    if (max <= 0) {
      return 1;
    }
    return Math.min(1, Math.max(0, window.scrollY / max));
  }

  var lastReported = -1;
  var reportScheduled = false;

  function reportProgress() {
    if (!hasBridge || typeof bridge.saveProgress !== "function") {
      return;
    }

    var progress = currentProgress();
    if (Math.abs(progress - lastReported) < 0.02 && progress < 0.99) {
      return;
    }

    lastReported = progress;
    try {
      bridge.saveProgress(location.href, progress);
    } catch (error) {
      /* Progress is best-effort; never break reading over it. */
    }
  }

  function scheduleReport() {
    if (reportScheduled) {
      return;
    }
    reportScheduled = true;
    window.requestAnimationFrame(function () {
      reportScheduled = false;
      reportProgress();
    });
  }

  /** Called by Kotlin after a page loads to resume where the reader left off. */
  window.__pocketRestore = function (progress) {
    if (typeof progress !== "number" || progress <= 0) {
      return;
    }
    var max = documentHeight() - window.innerHeight;
    if (max <= 0) {
      return;
    }
    window.scrollTo(0, Math.round(max * Math.min(1, progress)));
  };

  /** Called by Kotlin to match mdBook's stored theme on first launch. */
  window.__pocketSetTheme = function (theme) {
    if (!theme) {
      return;
    }
    try {
      localStorage.setItem("mdbook-theme", theme);
    } catch (error) {
      /* localStorage can be unavailable if storage is full. */
    }

    var known = ["light", "rust", "coal", "navy", "ayu"];
    document.documentElement.classList.forEach(function (name) {
      if (known.indexOf(name) !== -1) {
        document.documentElement.classList.remove(name);
      }
    });
    document.documentElement.classList.add(theme);
  };

  /** Kotlin scrolls the WebView itself when the reader changes the font size. */
  window.__pocketProgress = currentProgress;

  // ---------------------------------------------------------------------
  // Settings entry point inside mdBook's menu bar
  // ---------------------------------------------------------------------

  if (hasBridge && typeof bridge.openSettings === "function") {
    function addSettingsButton() {
      var bar = document.querySelector("#menu-bar") || document.body;
      if (!bar || document.querySelector(".pocket-settings-button")) {
        return;
      }

      var settingsButton = document.createElement("button");
      settingsButton.type = "button";
      settingsButton.className = "icon-button pocket-settings-button";
      settingsButton.title = "Python Pocket settings";
      settingsButton.setAttribute("aria-label", "Python Pocket settings");
      settingsButton.textContent = "\u2699\uFE0E";
      settingsButton.addEventListener("click", function (event) {
        event.preventDefault();
        bridge.openSettings();
      });

      var rightButtons = bar.querySelector(".right-buttons");
      if (rightButtons) {
        rightButtons.appendChild(settingsButton);
      } else {
        bar.appendChild(settingsButton);
      }
    }

    if (document.readyState === "loading") {
      document.addEventListener("DOMContentLoaded", addSettingsButton);
    } else {
      addSettingsButton();
    }
  }

  // ---------------------------------------------------------------------
  // Wiring
  // ---------------------------------------------------------------------

  window.addEventListener("scroll", scheduleReport, { passive: true });
  window.addEventListener("pagehide", reportProgress);
  window.addEventListener("visibilitychange", function () {
    if (document.visibilityState === "hidden") {
      reportProgress();
    }
  });
})();
