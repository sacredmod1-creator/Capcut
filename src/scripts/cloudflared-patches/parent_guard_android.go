// SPDX-License-Identifier: Apache-2.0
//go:build android

package main

import (
    "os"
    "strconv"
    "time"
)

// Keep the temporary daemon tied to the application's actual process, even if
// Android kills the editor without delivering a lifecycle callback.
func init() {
    parent, err := strconv.Atoi(os.Getenv("EMOCUT_PARENT_PID"))
    if err != nil || parent <= 1 || os.Getppid() != parent {
        os.Exit(2)
    }
    go func() {
        ticker := time.NewTicker(time.Second)
        defer ticker.Stop()
        deadline := time.NewTimer(30 * time.Minute)
        defer deadline.Stop()
        for {
            select {
            case <-ticker.C:
                if os.Getppid() != parent { os.Exit(0) }
            case <-deadline.C:
                os.Exit(0)
            }
        }
    }()
}
