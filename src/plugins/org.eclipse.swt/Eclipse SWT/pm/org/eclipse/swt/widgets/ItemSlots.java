package org.eclipse.swt.widgets;

/*
 * Copyright (c) 2026 EclipseOS2 Team.
 * This file is made available under the terms of the Common Public License v1.0
 * which accompanies this distribution, and is available at
 * http://www.eclipse.org/legal/cpl-v10.html
 */

/* Maps the IDs in native container records to SWT items. */
final class ItemSlots {
	private Item [] entries = new Item [4];
	private int [] nextFree = new int [4];
	private int firstFree = -1;
	private int nextId;

	int reserve () {
		if (firstFree != -1) {
			int id = firstFree;
			firstFree = nextFree [id];
			return id;
		}
		if (nextId == entries.length) {
			Item [] expanded = new Item [entries.length * 2];
			int [] expandedFree = new int [expanded.length];
			System.arraycopy (entries, 0, expanded, 0, nextId);
			// Growth only happens when the free list is empty.
			entries = expanded;
			nextFree = expandedFree;
		}
		return nextId++;
	}

	void set (int id, Item item) {
		entries [id] = item;
	}

	Item get (int id) {
		return id >= 0 && id < nextId ? entries [id] : null;
	}

	void release (int id) {
		entries [id] = null;
		nextFree [id] = firstFree;
		firstFree = id;
	}

	int limit () {
		return nextId;
	}
}
