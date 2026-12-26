#!/bin/sh
APP_BASE_NAME=`basename "$0"`
APP_HOME=`cd "${APP_BASE_NAME%/*}" >/dev/null && pwd -P || pwd`
DEFAULT_JVM_OPTS='"-Xmx64m" "-Xms64m"'
MAX_FD=maximum
warn () { echo "$*"; } >&2
die () { echo; echo "$*"; echo; exit 1; } >&2
cygwin=false; msys=false; mingw=false
case "`uname`" in CYGWIN* ) cygwin=true;; MSYS* ) msys=true;; MINGW* ) mingw=true;; esac
if [ -z "${JAVA_HOME:-}" ] ; then
  if readlink -f /usr/bin/java >/dev/null 2>&1 ; then JAVA_HOME=`readlink -f /usr/bin/java | sed 's:bin/java::'`; else JAVA_HOME=/usr/libexec/java_home; fi
fi
if [ -n "$cygwin" ] ; then APP_HOME=`cygpath --path --mixed "$APP_HOME"`; JAVA_HOME=`cygpath --path --mixed "$JAVA_HOME"`; fi
if [ -n "$msys" ] ; then APP_HOME=`msys2_path_conv "$APP_HOME"`; JAVA_HOME=`msys2_path_conv "$JAVA_HOME"`; fi
if [ -n "$mingw" ] ; then APP_HOME=`mingw_path_conv "$APP_HOME"`; JAVA_HOME=`mingw_path_conv "$JAVA_HOME"`; fi
CLASSPATH="$APP_HOME/gradle/wrapper/gradle-wrapper.jar"
if [ -n "$JAVA_HOME" ] ; then JAVACMD="$JAVA_HOME/bin/java"; else JAVACMD=java; fi
if [ ! -x "$JAVACMD" ] ; then die "ERROR: JAVA_HOME is set to an invalid directory: $JAVA_HOME
Please set the JAVA_HOME variable in your environment to match the location of your Java installation."; fi
if [ "$cygwin" = false ] && [ "$msys" = false ] && [ "$mingw" = false ] ; then
  case "$MAX_FD" in max*) MAX_FD=`ulimit -H -n`;; *) MAX_FD="$MAX_FD";; esac
  case "$MAX_FD" in  '' | soft) :;; *) ulimit -n "$MAX_FD" || warn "Could not query maximum file descriptor limit";; esac
else
  case "$MAX_FD" in max*) MAX_FD=2000;; *) MAX_FD="$MAX_FD";; esac
fi
if [ "$cygwin" = false ] && [ "$msys" = false ] && [ "$mingw" = false ] ; then
  case "$DEFAULT_JVM_OPTS" in *\ *) eval "set -- $DEFAULT_JVM_OPTS";; *) set -- $DEFAULT_JVM_OPTS;; esac
else
  set -- $DEFAULT_JVM_OPTS
fi
exec "$JAVACMD" "${JVM_OPTS:-}" "${GRADLE_OPTS:-}" "-Dorg.gradle.appname=$APP_BASE_NAME" -classpath "$CLASSPATH" org.gradle.wrapper.GradleWrapperMain "$@"
