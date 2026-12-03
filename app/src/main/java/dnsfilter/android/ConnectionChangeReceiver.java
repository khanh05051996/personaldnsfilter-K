/* 
 PersonalDNSFilter 1.5
 Copyright (C) 2017 Ingo Zenz

 This program is free software; you can redistribute it and/or
 modify it under the terms of the GNU General Public License
 as published by the Free Software Foundation; either version 2
 of the License, or (at your option) any later version.

 This program is distributed in the hope that it will be useful,
 but WITHOUT ANY WARRANTY; without even the implied warranty of
 MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 GNU General Public License for more details.

 You should have received a copy of the GNU General Public License
 along with this program; if not, write to the Free Software
 Foundation, Inc., 51 Franklin Street, Fifth Floor, Boston, MA 02110-1301 USA.

 Find the latest version at http://www.zenz-solutions.de/personaldnsfilter
 Contact:i.z@gmx.net 
 */

package dnsfilter.android;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.net.ConnectivityManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;

import dnsfilter.DNSServer;
import util.ExecutionEnvironment;
import util.Logger;

public class ConnectionChangeReceiver extends BroadcastReceiver implements Runnable {

	private static ConnectionChangeReceiver instance = new ConnectionChangeReceiver();
	private Handler debounceHandler;
	private volatile boolean quickForce = false;
	private volatile boolean pendingForce = false;

	private final Runnable quickCheckTask = new Runnable() {
		@Override
		public void run() {
			try {
				boolean doForce = quickForce;
				quickForce = false;
				DNSFilterService.possibleNetworkChange(doForce, true);
			} catch (Exception e) {
				Logger.getLogger().logException(e);
			}
		}
	};

	public static ConnectionChangeReceiver getInstance() {
		return instance;
	}

	private synchronized Handler getDebounceHandler() {
		if (debounceHandler == null) {
			HandlerThread thread = new HandlerThread("DNSNetChangeDebounce");
			thread.setDaemon(true);
			thread.start();
			debounceHandler = new Handler(thread.getLooper());
		}
		return debounceHandler;
	}

	@Override
	public synchronized void onReceive(Context context, Intent intent) {
		try {
			if (ExecutionEnvironment.getEnvironment().debug())
				Logger.getLogger().logLine("Received network connection event: " + (intent != null ? intent.getAction() : "null"));
			Bundle extras = intent != null ? intent.getExtras() : null;
			if (extras != null && extras.getBoolean(ConnectivityManager.EXTRA_NO_CONNECTIVITY, Boolean.FALSE)) {
				if (ExecutionEnvironment.getEnvironment().debug())
					Logger.getLogger().logLine("Network got disconnected!");
				DNSServer.invalidateOpenConnections(); //prevent hanging connections
			}

			scheduleDebouncedNetworkCheck();
		} catch (Exception e) {
			Logger.getLogger().logException(e);
		}
	}

	public void scheduleDebouncedNetworkCheck() {
		scheduleDebouncedNetworkCheck(false);
	}

	public void scheduleDebouncedNetworkCheck(boolean force) {
		try {
			if (force) {
				quickForce = true;
				pendingForce = true;
			}

			// Coalesce rapid Wi-Fi/5G callbacks off ConnectivityThread, plus 5s safety follow-up
			Handler handler = getDebounceHandler();
			handler.removeCallbacks(quickCheckTask);
			handler.postDelayed(quickCheckTask, 250L);
			handler.removeCallbacks(this);
			handler.postDelayed(this, 5000L);
		} catch (Exception e) {
			Logger.getLogger().logException(e);
		}
	}

	@Override
	public void run() {
		try {
			boolean doForce = pendingForce;
			pendingForce = false;
			DNSFilterService.possibleNetworkChange(doForce, true);
		} catch (Exception e) {
			Logger.getLogger().logException(e);
		}
	}


}
