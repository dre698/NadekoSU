#ifndef __KSU_H_UID_POLICY
#define __KSU_H_UID_POLICY

#include <linux/mutex.h>
#include <linux/types.h>
#include <linux/uaccess.h>

/* Serializes profile changes with snapshots. */
extern struct mutex ksu_uid_policy_mutex;

u64 ksu_uid_policy_generation(void);
/* Caller holds ksu_uid_policy_mutex. Wake readers after releasing it. */
void ksu_uid_policy_changed(void);
void ksu_uid_policy_notify(void);
/*
 * Manager set changed. Lock free and safe in atomic context: call it after the
 * manager list has been updated. Snapshots read the generation before the
 * data, so a concurrent change is never lost, at worst it is reported twice.
 */
void ksu_uid_policy_manager_changed(void);

int ksu_uid_policy_get_snapshot(void __user *arg);
int ksu_uid_policy_get_event_fd(void __user *arg);

#endif
