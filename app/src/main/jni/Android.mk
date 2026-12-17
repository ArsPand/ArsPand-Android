# Two shared libraries are built:
#   libhev-socks5-tunnel.so  tun2socks engine (git submodule third_party/hev-socks5-tunnel)
#   libarspand.so            the JNI bridge + ArsPandCore (prebuilt static library, see scripts/build-core-android.sh)
MY_PATH := $(call my-dir)
REPO_ROOT := $(abspath $(MY_PATH)/../../../..)
HEV_DIR := $(REPO_ROOT)/third_party/hev-socks5-tunnel
CORE_DIR := $(REPO_ROOT)/app/native/core

ifeq ($(wildcard $(HEV_DIR)/Android.mk),)
$(error hev-socks5-tunnel is missing: run "git submodule update --init --recursive")
endif
ifeq ($(wildcard $(CORE_DIR)/$(TARGET_ARCH_ABI)/lib/libArsPandCore_full.a),)
$(error ArsPandCore is not built for $(TARGET_ARCH_ABI): run scripts/build-core-android.sh <ArsPandCore directory>)
endif

# hev-socks5-tunnel (also defines its own yaml, lwip and hev-task-system modules)
include $(HEV_DIR)/Android.mk

LOCAL_PATH := $(MY_PATH)
include $(CLEAR_VARS)
LOCAL_MODULE := arspand_core
LOCAL_SRC_FILES := $(CORE_DIR)/$(TARGET_ARCH_ABI)/lib/libArsPandCore_full.a
LOCAL_EXPORT_C_INCLUDES := $(CORE_DIR)/$(TARGET_ARCH_ABI)/include/ArsPandCore
include $(PREBUILT_STATIC_LIBRARY)

LOCAL_PATH := $(MY_PATH)
include $(CLEAR_VARS)
LOCAL_MODULE := arspand
LOCAL_SRC_FILES := $(MY_PATH)/arspand_jni.cpp
LOCAL_CPPFLAGS := -std=c++17 -fexceptions -frtti -Wall
LOCAL_STATIC_LIBRARIES := arspand_core
LOCAL_LDLIBS := -llog
LOCAL_LDFLAGS += -Wl,-z,max-page-size=16384
include $(BUILD_SHARED_LIBRARY)
