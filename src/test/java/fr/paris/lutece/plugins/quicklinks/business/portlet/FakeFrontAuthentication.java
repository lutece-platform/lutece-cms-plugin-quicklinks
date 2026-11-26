/*
 * Copyright (c) 2002-2026, City of Paris
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions
 * are met:
 *
 *  1. Redistributions of source code must retain the above copyright notice
 *     and the following disclaimer.
 *
 *  2. Redistributions in binary form must reproduce the above copyright notice
 *     and the following disclaimer in the documentation and/or other materials
 *     provided with the distribution.
 *
 *  3. Neither the name of 'Mairie de Paris' nor 'Lutece' nor the names of its
 *     contributors may be used to endorse or promote products derived from
 *     this software without specific prior written permission.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS"
 * AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE
 * IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE
 * ARE DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT HOLDERS OR CONTRIBUTORS BE
 * LIABLE FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR
 * CONSEQUENTIAL DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF
 * SUBSTITUTE GOODS OR SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS
 * INTERRUPTION) HOWEVER CAUSED AND ON ANY THEORY OF LIABILITY, WHETHER IN
 * CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE)
 * ARISING IN ANY WAY OUT OF THE USE OF THIS SOFTWARE, EVEN IF ADVISED OF THE
 * POSSIBILITY OF SUCH DAMAGE.
 *
 * License 1.0
 */
package fr.paris.lutece.plugins.quicklinks.business.portlet;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.Arrays;

import fr.paris.lutece.portal.service.security.LuteceAuthentication;
import fr.paris.lutece.portal.service.security.LuteceUser;
import fr.paris.lutece.portal.service.security.SecurityService;

/**
 * Turns the front office authentication of the core on for a test: a fake authentication service whose users get the roles they
 * were given. {@link #close()} puts the previous state back.
 */
public final class FakeFrontAuthentication implements AutoCloseable
{
    private final Object _previousService;
    private final boolean _bPreviousEnable;
    private final LuteceAuthentication _authentication;

    public FakeFrontAuthentication( ) throws ReflectiveOperationException
    {
        this( false );
    }

    /**
     * @param bMultiAuthentication
     *            true to declare a multi-authentication, as MyLutece does on a site: a visitor not registered in the
     *            request is then looked up through the HTTP request
     */
    public FakeFrontAuthentication( boolean bMultiAuthentication ) throws ReflectiveOperationException
    {
        _previousService = field( "_authenticationService" ).get( null );
        _bPreviousEnable = field( "_bEnable" ).getBoolean( null );
        _authentication = (LuteceAuthentication) Proxy.newProxyInstance( getClass( ).getClassLoader( ), new Class<?> [ ] {
                LuteceAuthentication.class
        }, ( proxy, method, args ) -> {
            switch( method.getName( ) )
            {
                case "isUserInRole":
                    return Arrays.asList( ( (LuteceUser) args [0] ).getRoles( ) ).contains( args [2] );
                case "getRolesByUser":
                    return ( (LuteceUser) args [0] ).getRoles( );
                case "getAuthServiceName":
                case "getAuthType":
                    return "fake";
                case "hashCode":
                    return System.identityHashCode( proxy );
                case "equals":
                    return proxy == args [0];
                case "toString":
                    return "FakeFrontAuthentication";
                case "isMultiAuthenticationSupported":
                    return bMultiAuthentication;
                default:
                    return method.getReturnType( ) == boolean.class ? Boolean.FALSE : null;
            }
        } );
        field( "_authenticationService" ).set( null, _authentication );
        field( "_bEnable" ).setBoolean( null, true );
    }

    /**
     * @param strName
     *            the user name
     * @param roles
     *            the roles of the user
     * @return a user of the fake authentication
     */
    public LuteceUser user( String strName, String... roles )
    {
        LuteceUser user = new LuteceUser( strName, _authentication )
        {
            private static final long serialVersionUID = 1L;
        };
        user.setRoles( Arrays.asList( roles ) );

        return user;
    }

    @Override
    public void close( ) throws ReflectiveOperationException
    {
        field( "_authenticationService" ).set( null, _previousService );
        field( "_bEnable" ).setBoolean( null, _bPreviousEnable );
    }

    private static Field field( String strName ) throws NoSuchFieldException
    {
        Field field = SecurityService.class.getDeclaredField( strName );
        field.setAccessible( true );

        return field;
    }
}
