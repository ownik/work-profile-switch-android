package com.ownik.workprofileswitch;

interface IQuietModePermissionService {
    void grantQuietModePermission() = 0;
    oneway void destroy() = 16777114;
}
