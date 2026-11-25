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
package fr.paris.lutece.plugins.quicklinks.business;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.security.SecureRandom;

import org.junit.jupiter.api.Test;

import fr.paris.lutece.plugins.quicklinks.service.QuicklinksPlugin;
import fr.paris.lutece.portal.service.plugin.Plugin;
import fr.paris.lutece.portal.service.plugin.PluginService;
import fr.paris.lutece.test.LuteceTestCase;

/**
 * The copy of a quicklinks keeps its settings.
 */
public class QuicklinksCopyTest extends LuteceTestCase
{
    @Test
    public void testCopyKeepsTheCssStyle( )
    {
        Plugin plugin = PluginService.getPlugin( QuicklinksPlugin.PLUGIN_NAME );
        Quicklinks quicklinks = new Quicklinks( );
        quicklinks.setTitle( "quicklinks" + new SecureRandom( ).nextLong( ) );
        quicklinks.setType( QuicklinksType.PORTLET );
        quicklinks.setWorkgroup( "all" );
        quicklinks.setRoleKey( Quicklinks.ROLE_NONE );
        quicklinks.setEnabled( false );
        quicklinks.setCssStyle( "copy-css-style" );
        QuicklinksHome.create( quicklinks, plugin );
        Quicklinks copy = null;

        try
        {
            copy = quicklinks.copy( plugin, "copy of " + quicklinks.getTitle( ) );
            assertEquals( "copy-css-style", QuicklinksHome.findByPrimaryKey( copy.getId( ), plugin ).getCssStyle( ), "the copy should keep the CSS style" );
        }
        finally
        {
            QuicklinksHome.remove( quicklinks.getId( ), plugin );
            if ( copy != null )
            {
                QuicklinksHome.remove( copy.getId( ), plugin );
            }
        }
    }
}
