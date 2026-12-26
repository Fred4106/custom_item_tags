/*
 * Copyright (c) 2023, Agustin <amalki.career@gmail.com>
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions are met:
 *
 * 1. Redistributions of source code must retain the above copyright notice, this
 *    list of conditions and the following disclaimer.
 * 2. Redistributions in binary form must reproduce the above copyright notice,
 *    this list of conditions and the following disclaimer in the documentation
 *    and/or other materials provided with the distribution.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS" AND
 * ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED
 * WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE
 * DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT OWNER OR CONTRIBUTORS BE LIABLE FOR
 * ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES
 * (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES;
 * LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND
 * ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT
 * (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS
 * SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
 */

package com.CustomItemTags;

import com.google.inject.Provides;
import javax.inject.Inject;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.api.KeyCode;
import java.util.ArrayList;
import java.util.List;
import java.util.Collection;
import java.util.stream.Collectors;

import net.runelite.client.config.ConfigManager;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.api.events.MenuOpened;
import net.runelite.api.MenuEntry;
import net.runelite.api.MenuAction;
import net.runelite.api.Menu;
import net.runelite.client.input.KeyManager;
import net.runelite.api.widgets.Widget;
import net.runelite.api.widgets.InterfaceID;
import net.runelite.client.game.chatbox.ChatboxPanelManager;
import net.runelite.client.callback.ClientThread;

@Slf4j
@PluginDescriptor(
	name = "Custom Item Tags"
)
public class CustomItemTagsPlugin extends Plugin
{
	static Collection<CustomTag> customTags = new ArrayList<>();
	@Inject
	private Client client;
	@Inject
	private CustomItemTagsConfig config;
	@Inject
	private OverlayManager overlayManager;
	@Inject
	private CustomItemTagsOverlay overlay;
	@Inject
	private KeyManager keyManager;
	@Inject
	private ChatboxPanelManager chatboxPanelManager;
	@Inject
	private ClientThread clientThread;
	@Inject
	private ConfigManager configManager;

	@Provides
	CustomItemTagsConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(CustomItemTagsConfig.class);
	}

	public void reloadCustomSwaps()
	{
		customTags.clear();
		customTags.addAll(loadCustomTags(config.getCustomTags()));
	}

	private Collection<? extends CustomTag> loadCustomTags(String customTags)
	{
		List<CustomTag> tags = new ArrayList<>();
		for (String customTag : customTags.split("\n"))
		{
			if (customTag.trim().equals("")) continue;
			tags.add(CustomTag.fromString(customTag));
		}
		return tags;
	}

//	protected static Collection<CustomTag> getTags(){
//		return customTags;
//	}

	protected static CustomTag[] getTagsForItem(int itemId)
	{
		return customTags.stream().filter(s -> s.itemID == itemId).<CustomTag>toArray(CustomTag[]::new);
	}

//	private String getTagForItem(int itemId)
//	{
//		for (CustomTag tag : customTags)
//		{
//			if (tag.itemID == itemId)
//			{
//				return tag.tag;
//			}
//		}
//		return null;
//	}
//
//	private CustomTagLocation getLocForItem(int itemId)
//	{
//		for (CustomTag tag : customTags)
//		{
//			if (tag.itemID == itemId)
//			{
//				return tag.loc;
//			}
//		}
//		return null;
//	}

	private void removeTag(CustomTag toRemove)
	{
		customTags.remove(toRemove);
		String newConfig = customTags.stream().map(CustomTag::toLine)
			.collect(Collectors.joining("\n"));
		config.setCustomTags(newConfig);
//		String[] lines = config.getCustomTags().split("\n");
//		StringBuilder newConfig = new StringBuilder();
//
//		for (String line : lines)
//		{
//			if (line.trim().isEmpty())
//			{
//				continue;
//			}
//
//			CustomTag tag = CustomTag.fromString(line);
//			if (tag.itemID != itemId)
//			{
//				if (newConfig.length() > 0)
//				{
//					newConfig.append("\n");
//				}
//				newConfig.append(line);
//			}
//		}
//
//		config.setCustomTags(newConfig.toString());
	}

	private void createTagDialog(int itemId)
	{
		chatboxPanelManager.openTextInput("Enter custom tag text:")
			.addCharValidator(c -> c != ',')
			.value("")
			.onDone((input) ->
			{
				clientThread.invoke(() ->
				{
					if (input != null && !input.trim().isEmpty())
					{
						addTag(itemId, input.trim());
					}
				});
			})
			.build();
	}
	private void editTagDialog(CustomTag existingTag)
	{
		chatboxPanelManager.openTextInput("Enter custom tag text:")
			.addCharValidator(c -> c != ',')
			.value(existingTag.tag)
			.onDone((input) ->
			{
				clientThread.invoke(() ->
				{
					if (input != null && !input.trim().isEmpty())
					{
						editTag(existingTag, input.trim());
					}
				});
			})
			.build();
	}
	private void moveTagDialog(CustomTag tag)
	{
		var builder = chatboxPanelManager.openTextMenuInput("Set tag location for \""+tag.itemID+"\".");

		if(tag.loc != CustomTagLocation.BOTTOM_LEFT)
			builder = builder.option("1. Bottom Left", () ->
				clientThread.invoke(() ->
				{
					moveTag(tag, CustomTagLocation.BOTTOM_LEFT);
				}));
		if(tag.loc != CustomTagLocation.BOTTOM_RIGHT)
			builder = builder.option("2. Bottom Right", () ->
				clientThread.invoke(() ->
				{
					moveTag(tag, CustomTagLocation.BOTTOM_RIGHT);
				}));
		if(tag.loc != CustomTagLocation.TOP_LEFT)
			builder = builder.option("3. Top Left", () ->
				clientThread.invoke(() ->
				{
					moveTag(tag, CustomTagLocation.TOP_LEFT);
				}));
		if(tag.loc != CustomTagLocation.TOP_RIGHT)
			builder = builder.option("4. Top Right", () ->
				clientThread.invoke(() ->
				{
					moveTag(tag, CustomTagLocation.TOP_RIGHT);
				}));

		builder.build();
	}

	@Subscribe
	public void onConfigChanged(ConfigChanged configChanged) {
		if (configChanged.getGroup().equals("Custom Item Tags")) {
			reloadCustomSwaps();
		}
	}

	@Subscribe
	public void onMenuOpened(final MenuOpened event)
	{
		if (!client.isKeyPressed(KeyCode.KC_SHIFT) || !config.shiftMenuOption())
		{
			return;
		}

		final MenuEntry[] entries = event.getMenuEntries();
		for (int idx = entries.length - 1; idx >= 0; --idx)
		{
			final MenuEntry entry = entries[idx];
			final Widget w = entry.getWidget();

			if (w != null && (w.getId() >>> 16) == InterfaceID.INVENTORY
					&& "Examine".equals(entry.getOption()) && entry.getIdentifier() == 10)
			{
				final int itemId = w.getItemId();
				final CustomTag[] tags = getTagsForItem(itemId);

				if(tags.length <= 1) {
					// Create parent menu entry with type RUNELITE
					final MenuEntry parent = client.createMenuEntry(idx)
						.setOption("Text tag")
						.setTarget(entry.getTarget())
						.setType(MenuAction.RUNELITE);

					// Create submenu from parent
					final Menu submenu = parent.createSubMenu();

					CustomTag headTag = tags.length == 0?null:tags[0];

					if (headTag == null)
					{
						// No existing tag - show "Set" submenu option
						submenu.createMenuEntry(0)
								.setOption("Set")
								.setType(MenuAction.RUNELITE)
								.onClick(e -> createTagDialog(itemId));
					}
					else
					{
						// Tag exists - show "Edit" and "Remove" submenu options
						submenu.createMenuEntry(0)
								.setOption("Edit")
								.setType(MenuAction.RUNELITE)
								.onClick(e -> editTagDialog(headTag));

						submenu.createMenuEntry(0)
								.setOption("Remove")
								.setType(MenuAction.RUNELITE)
								.onClick(e -> removeTag(headTag));

						submenu.createMenuEntry(0)
							.setOption("Move")
							.setType(MenuAction.RUNELITE)
							.onClick(e -> moveTagDialog(headTag));
					}
				}
			}
		}
	}
	void editTag(CustomTag tag, String newText)
	{
		tag.setTag(newText);
		String newConfig = customTags.stream().map(CustomTag::toLine)
			.collect(Collectors.joining("\n"));
		config.setCustomTags(newConfig);
	}

	void addTag(int itemId, String itemTag)
	{
		customTags.add(new CustomTag(itemTag, itemId));
		String newConfig = customTags.stream().map(CustomTag::toLine)
			.collect(Collectors.joining("\n"));
		config.setCustomTags(newConfig);
	}

	void moveTag(CustomTag tag, CustomTagLocation nLocation)
	{
		tag.setLoc(nLocation);
		String newConfig = customTags.stream().map(CustomTag::toLine)
			.collect(Collectors.joining("\n"));
		config.setCustomTags(newConfig);
	}


	@Override
	protected void startUp()
	{
		reloadCustomSwaps();
		overlayManager.add(overlay);
	}

	@Override
	protected void shutDown()
	{
		overlayManager.remove(overlay);
	}

}
