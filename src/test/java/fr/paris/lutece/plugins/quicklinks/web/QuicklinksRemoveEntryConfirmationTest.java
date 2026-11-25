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
package fr.paris.lutece.plugins.quicklinks.web;

import java.security.SecureRandom;
import java.util.Locale;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import fr.paris.lutece.plugins.quicklinks.business.EntryHome;
import fr.paris.lutece.plugins.quicklinks.business.EntryInternalLink;
import fr.paris.lutece.plugins.quicklinks.business.EntryTypeHome;
import fr.paris.lutece.plugins.quicklinks.business.IEntry;
import fr.paris.lutece.plugins.quicklinks.business.Quicklinks;
import fr.paris.lutece.plugins.quicklinks.business.QuicklinksHome;
import fr.paris.lutece.plugins.quicklinks.business.QuicklinksType;
import fr.paris.lutece.plugins.quicklinks.service.QuicklinksPlugin;
import fr.paris.lutece.portal.business.rbac.RBAC;
import fr.paris.lutece.portal.business.rbac.RBACHome;
import fr.paris.lutece.portal.business.rbac.RBACRole;
import fr.paris.lutece.portal.business.user.AdminUser;
import fr.paris.lutece.portal.service.message.AdminMessageService;
import fr.paris.lutece.portal.service.plugin.Plugin;
import fr.paris.lutece.portal.service.plugin.PluginService;
import fr.paris.lutece.test.AdminUserUtils;
import fr.paris.lutece.test.LuteceTestCase;
import fr.paris.lutece.test.mocks.MockHttpServletRequest;
import jakarta.inject.Inject;

/**
 * The confirmation of the removal of an entry announces the sub-entries removed with it.
 */
public class QuicklinksRemoveEntryConfirmationTest extends LuteceTestCase
{
    private static final String ROLE_KEY = "junit_quicklinks_remove_entry";
    private static final int ENTRY_TYPE_INTERNAL_LINK = 4;

    @Inject
    private QuicklinksJspBean _bean;

    private Plugin _plugin;
    private Quicklinks _quicklinks;
    private RBAC _rbac;

    @BeforeEach
    protected void createData( )
    {
        _plugin = PluginService.getPlugin( QuicklinksPlugin.PLUGIN_NAME );
        _quicklinks = new Quicklinks( );
        _quicklinks.setTitle( "quicklinks" + new SecureRandom( ).nextLong( ) );
        _quicklinks.setType( QuicklinksType.PORTLET );
        _quicklinks.setWorkgroup( "all" );
        _quicklinks.setRoleKey( Quicklinks.ROLE_NONE );
        _quicklinks.setEnabled( true );
        QuicklinksHome.create( _quicklinks, _plugin );

        _rbac = new RBAC( );
        _rbac.setRoleKey( ROLE_KEY );
        _rbac.setResourceTypeKey( Quicklinks.RESOURCE_TYPE );
        _rbac.setResourceId( RBAC.WILDCARD_RESOURCES_ID );
        _rbac.setPermissionKey( RBAC.WILDCARD_PERMISSIONS_KEY );
        RBACHome.create( _rbac );
    }

    @AfterEach
    protected void removeData( )
    {
        QuicklinksHome.remove( _quicklinks.getId( ), _plugin );
        RBACHome.remove( _rbac.getRBACId( ) );
    }

    @Test
    public void testConfirmationAnnouncesTheSubEntries( ) throws Exception
    {
        IEntry parent = create( EntryHome.ROOT_PARENT_ID );
        IEntry child = create( parent.getId( ) );
        create( child.getId( ) );

        String strFrench = confirmationText( parent, Locale.FRENCH );
        assertTrue( strFrench.contains( "2 sous-entr" ), "the confirmation should announce the 2 sub-entries: " + strFrench );
        String strEnglish = confirmationText( parent, Locale.ENGLISH );
        assertTrue( strEnglish.contains( "2 sub-entries" ), "the confirmation should announce the 2 sub-entries: " + strEnglish );
    }

    @Test
    public void testConfirmationOfAnEntryWithoutSubEntry( ) throws Exception
    {
        IEntry leaf = create( EntryHome.ROOT_PARENT_ID );

        String strFrench = confirmationText( leaf, Locale.FRENCH );
        assertFalse( strFrench.contains( "sous-entr" ), "no sub-entry to announce: " + strFrench );
    }

    private String confirmationText( IEntry entry, Locale locale ) throws Exception
    {
        MockHttpServletRequest request = new MockHttpServletRequest( );
        request.addParameter( "entry_id", String.valueOf( entry.getId( ) ) );
        AdminUser user = new AdminUser( );
        user.setRoles( Map.of( ROLE_KEY, new RBACRole( ROLE_KEY, ROLE_KEY ) ) );
        AdminUserUtils.registerAdminUserWithRight( request, user, QuicklinksJspBean.RIGHT_MANAGE_QUICKLINKS );

        _bean.init( request, QuicklinksJspBean.RIGHT_MANAGE_QUICKLINKS );
        try
        {
            _bean.getConfirmRemoveEntry( request );
        }
        catch( NullPointerException e )
        {
            // the redirection needs the response set by processController (not called: no bean validation in the
            // test classpath); the confirmation message is prepared before the redirection
        }

        assertNotNull( AdminMessageService.getMessage( request ), "a confirmation message should be prepared" );

        return AdminMessageService.getMessage( request ).getText( locale );
    }

    private IEntry create( int nIdParent )
    {
        EntryInternalLink entry = new EntryInternalLink( );
        entry.setEntryType( EntryTypeHome.findByPrimaryKey( ENTRY_TYPE_INTERNAL_LINK, _plugin ) );
        entry.setIdQuicklinks( _quicklinks.getId( ) );
        entry.setIdParent( nIdParent );
        entry.setIdOrder( 0 );
        entry.setTitle( "entry" );
        entry.setContent( "entry" );

        return EntryHome.create( entry, _plugin );
    }
}
