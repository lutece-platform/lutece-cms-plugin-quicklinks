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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import jakarta.inject.Inject;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import fr.paris.lutece.plugins.quicklinks.business.EntryHome;
import fr.paris.lutece.plugins.quicklinks.business.EntryInternalLink;
import fr.paris.lutece.plugins.quicklinks.business.EntryTypeHome;
import fr.paris.lutece.plugins.quicklinks.business.Quicklinks;
import fr.paris.lutece.plugins.quicklinks.business.QuicklinksHome;
import fr.paris.lutece.plugins.quicklinks.business.QuicklinksType;
import fr.paris.lutece.plugins.quicklinks.service.QuicklinksPlugin;
import fr.paris.lutece.plugins.quicklinks.web.QuicklinksInclude;
import fr.paris.lutece.portal.business.page.Page;
import fr.paris.lutece.portal.business.portlet.Portlet;
import fr.paris.lutece.portal.service.page.IPageService;
import fr.paris.lutece.portal.service.plugin.Plugin;
import fr.paris.lutece.portal.service.plugin.PluginService;
import fr.paris.lutece.portal.service.portal.PortalService;
import fr.paris.lutece.portal.service.security.SecurityService;
import fr.paris.lutece.portal.web.LocalVariables;
import fr.paris.lutece.test.LuteceTestCase;
import fr.paris.lutece.test.mocks.MockHttpServletRequest;
import fr.paris.lutece.test.mocks.MockHttpServletResponse;

/**
 * The role of a quicklinks restricts its display in the front office, as a portlet and as an include.
 */
public class QuicklinksRoleTest extends LuteceTestCase
{
    private static final String ROLE = "quicklinks_role_test";
    private static final String OTHER_ROLE = "quicklinks_other_role_test";
    // internal link entries: the HSQL test database has no quicklinks_entry_text table
    private static final int ENTRY_TYPE_INTERNAL_LINK = 4;
    private static final int TEMPLATE_ONE_COLUMN = 2;

    private Plugin _plugin;
    private int _nPageId;
    private final List<Quicklinks> _listQuicklinks = new ArrayList<>( );
    private QuicklinksPortlet _portlet;

    @Inject
    private IPageService _pageService;

    @BeforeEach
    protected void setUp( ) throws Exception
    {
        super.setUp( );
        _plugin = PluginService.getPlugin( QuicklinksPlugin.PLUGIN_NAME );

        Page page = new Page( );
        page.setParentPageId( PortalService.getRootPageId( ) );
        page.setPageTemplateId( TEMPLATE_ONE_COLUMN );
        page.setName( "QuicklinksRoleTestPage" );
        page.setDescription( "QuicklinksRoleTestPage" );
        _pageService.createPage( page );
        _nPageId = page.getId( );
    }

    @AfterEach
    protected void tearDown( ) throws Exception
    {
        if ( _portlet != null )
        {
            QuicklinksPortletHome.getInstance( ).remove( _portlet );
        }
        for ( Quicklinks quicklinks : _listQuicklinks )
        {
            QuicklinksHome.remove( quicklinks.getId( ), _plugin );
        }
        _pageService.removePage( _nPageId );
        LocalVariables.remove( );
        super.tearDown( );
    }

    @Test
    public void testPortletOfARoleIsHiddenFromTheUsersWithoutTheRole( ) throws Exception
    {
        String strText = "entry" + new SecureRandom( ).nextLong( );
        Quicklinks quicklinks = createQuicklinks( QuicklinksType.PORTLET, ROLE, strText );
        _portlet = createPortlet( quicklinks );

        try ( FakeFrontAuthentication authentication = new FakeFrontAuthentication( ) )
        {
            MockHttpServletRequest anonymous = request( );
            assertEquals( "", _portlet.getHtmlContent( anonymous ), "an anonymous visitor should get an empty portlet" );

            MockHttpServletRequest other = request( );
            SecurityService.getInstance( ).registerUser( other, authentication.user( "other", OTHER_ROLE ) );
            assertEquals( "", _portlet.getHtmlContent( other ), "a user without the role should get an empty portlet" );

            MockHttpServletRequest member = request( );
            SecurityService.getInstance( ).registerUser( member, authentication.user( "member", ROLE ) );
            assertTrue( _portlet.getHtmlContent( member ).contains( strText ), "a user with the role should see the portlet" );
        }
    }

    @Test
    public void testIncludeFollowsTheRoleOfEachQuicklinks( ) throws Exception
    {
        Quicklinks restricted = createQuicklinks( QuicklinksType.INCLUDE, ROLE, "restricted" );
        Quicklinks open = createQuicklinks( QuicklinksType.INCLUDE, Quicklinks.ROLE_NONE, "open" );
        String strRestricted = QuicklinksInclude.getQuicklinksMarkerPrefix( ) + restricted.getId( );
        String strOpen = QuicklinksInclude.getQuicklinksMarkerPrefix( ) + open.getId( );

        try ( FakeFrontAuthentication authentication = new FakeFrontAuthentication( ) )
        {
            Map<String, Object> anonymous = include( request( ) );
            assertFalse( anonymous.containsKey( strRestricted ), "an anonymous visitor should not get the include of a role" );
            assertTrue( anonymous.containsKey( strOpen ), "an anonymous visitor should get the include without role" );

            MockHttpServletRequest otherRequest = request( );
            SecurityService.getInstance( ).registerUser( otherRequest, authentication.user( "other", OTHER_ROLE ) );
            Map<String, Object> other = include( otherRequest );
            assertFalse( other.containsKey( strRestricted ), "a user without the role should not get the include of the role" );
            assertTrue( other.containsKey( strOpen ), "a user with another role should still get the include without role" );

            MockHttpServletRequest memberRequest = request( );
            SecurityService.getInstance( ).registerUser( memberRequest, authentication.user( "member", ROLE ) );
            Map<String, Object> member = include( memberRequest );
            assertTrue( member.containsKey( strRestricted ), "a user with the role should get the include of the role" );
            assertTrue( member.containsKey( strOpen ), "a user with the role should get the include without role" );
        }
    }

    /**
     * The page indexer renders the pages without request: the portlet of a role is left out instead of failing, the
     * portlet without role is still rendered
     */
    @Test
    public void testPortletRenderedWithoutRequestByThePageIndexer( ) throws Exception
    {
        String strRestricted = "restricted" + new SecureRandom( ).nextLong( );
        String strOpen = "open" + new SecureRandom( ).nextLong( );
        Quicklinks restricted = createQuicklinks( QuicklinksType.PORTLET, ROLE, strRestricted );
        Quicklinks open = createQuicklinks( QuicklinksType.PORTLET, Quicklinks.ROLE_NONE, strOpen );

        // multi-authentication, as on a site with MyLutece: an unregistered visitor is looked up in the request
        try ( FakeFrontAuthentication authentication = new FakeFrontAuthentication( true ) )
        {
            assertFalse( restricted.isVisible( null ), "without request, the quicklinks of a role should not be visible" );
            assertTrue( open.isVisible( null ), "without request, the quicklinks without role should stay visible" );

            _portlet = createPortlet( restricted );
            assertEquals( "", _portlet.getHtmlContent( null ), "the indexer should get an empty portlet for a role" );
            QuicklinksPortletHome.getInstance( ).remove( _portlet );

            _portlet = createPortlet( open );
            assertTrue( _portlet.getHtmlContent( null ).contains( strOpen ), "the indexer should get the portlet without role" );
        }
    }

    private Map<String, Object> include( MockHttpServletRequest request )
    {
        Map<String, Object> rootModel = new HashMap<>( );
        new QuicklinksInclude( ).fillTemplate( rootModel, null, 0, request );

        return rootModel;
    }

    private MockHttpServletRequest request( )
    {
        MockHttpServletRequest request = new MockHttpServletRequest( );
        LocalVariables.setLocal( null, request, new MockHttpServletResponse( ) );

        return request;
    }

    private Quicklinks createQuicklinks( QuicklinksType type, String strRole, String strText )
    {
        Quicklinks quicklinks = new Quicklinks( );
        quicklinks.setTitle( "quicklinks" + new SecureRandom( ).nextLong( ) );
        quicklinks.setType( type );
        quicklinks.setWorkgroup( "all" );
        quicklinks.setRoleKey( strRole );
        quicklinks.setEnabled( true );
        QuicklinksHome.create( quicklinks, _plugin );
        _listQuicklinks.add( quicklinks );

        EntryInternalLink entry = new EntryInternalLink( );
        entry.setEntryType( EntryTypeHome.findByPrimaryKey( ENTRY_TYPE_INTERNAL_LINK, _plugin ) );
        entry.setIdQuicklinks( quicklinks.getId( ) );
        entry.setIdParent( EntryHome.ROOT_PARENT_ID );
        entry.setIdOrder( 0 );
        entry.setTitle( strText );
        entry.setContent( strText );
        EntryHome.create( entry, _plugin );

        return quicklinks;
    }

    private QuicklinksPortlet createPortlet( Quicklinks quicklinks )
    {
        QuicklinksPortlet portlet = new QuicklinksPortlet( );
        portlet.setQuicklinksId( quicklinks.getId( ) );
        portlet.setPortletTypeId( QuicklinksPortletHome.getInstance( ).getPortletTypeId( ) );
        portlet.setPluginName( QuicklinksPlugin.PLUGIN_NAME );
        portlet.setPageId( _nPageId );
        portlet.setStyleId( 0 );
        portlet.setColumn( 1 );
        portlet.setOrder( 1 );
        portlet.setName( "QuicklinksRoleTest" );
        portlet.setStatus( Portlet.STATUS_PUBLISHED );
        portlet.setDisplayPortletTitle( 0 );
        portlet.setDeviceDisplayFlags( Portlet.FLAG_DISPLAY_ON_NORMAL_DEVICE | Portlet.FLAG_DISPLAY_ON_LARGE_DEVICE | Portlet.FLAG_DISPLAY_ON_XLARGE_DEVICE );
        QuicklinksPortletHome.getInstance( ).create( portlet );

        return portlet;
    }
}
