chrome.runtime.onInstalled.addListener(() => {
  chrome.contextMenus.create({
    id: "translate-to-darija",
    title: 'Translate "%s" to Darija',
    contexts: ["selection"],
  });

  chrome.sidePanel.setPanelBehavior({ openPanelOnActionClick: true });
});

chrome.contextMenus.onClicked.addListener((info, tab) => {
  if (
    info.menuItemId === "translate-to-darija" &&
    info.selectionText &&
    tab?.windowId
  ) {
    chrome.storage.session.set({
      selectedText: info.selectionText.trim(),
      updatedAt: Date.now(),
    });
    chrome.sidePanel.open({ windowId: tab.windowId });
  }
});
