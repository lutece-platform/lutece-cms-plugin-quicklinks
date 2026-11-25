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

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.security.SecureRandom;

import jakarta.inject.Inject;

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
import fr.paris.lutece.portal.business.page.Page;
import fr.paris.lutece.portal.business.portlet.Portlet;
import fr.paris.lutece.portal.service.page.IPageService;
import fr.paris.lutece.portal.service.page.PortletCacheService;
import fr.paris.lutece.portal.service.plugin.Plugin;
import fr.paris.lutece.portal.service.plugin.PluginService;
import fr.paris.lutece.portal.service.portal.PortalService;
import fr.paris.lutece.test.LuteceTestCase;

/**
 * A change to a quicklinks or to one of its entries removes the cached content of the portlets that show it.
 */
public class QuicklinksPortletCacheTest extends LuteceTestCase
{
    private static final int ENTRY_TYPE_INTERNAL_LINK = 4;
    private static final int TEMPLATE_ONE_COLUMN = 2;

    private Plugin _plugin;
    private int _nPageId;
    private Quicklinks _quicklinks;
    private QuicklinksPortlet _portlet;
    private boolean _bCacheWasEnabled;
    private String _strKey;

    @Inject
    private IPageService _pageService;

    @Inject
    private PortletCacheService _portletCache;

    @BeforeEach
    protected void setUp( ) throws Exception
    {
        super.setUp( );
        _plugin = PluginService.getPlugin( QuicklinksPlugin.PLUGIN_NAME );

        Page page = new Page( );
        page.setParentPageId( PortalService.getRootPageId( ) );
        page.setPageTemplateId( TEMPLATE_ONE_COLUMN );
        page.setName( "QuicklinksPortletCacheTestPage" );
        page.setDescription( "QuicklinksPortletCacheTestPage" );
        _pageService.createPage( page );
        _nPageId = page.getId( );

        _quicklinks = new Quicklinks( );
        _quicklinks.setTitle( "quicklinks" + new SecureRandom( ).nextLong( ) );
        _quicklinks.setType( QuicklinksType.PORTLET );
        _quicklinks.setWorkgroup( "all" );
        _quicklinks.setRoleKey( Quicklinks.ROLE_NONE );
        _quicklinks.setEnabled( true );
        QuicklinksHome.create( _quicklinks, _plugin );

        _portlet = new QuicklinksPortlet( );
        _portlet.setQuicklinksId( _quicklinks.getId( ) );
        _portlet.setPortletTypeId( QuicklinksPortletHome.getInstance( ).getPortletTypeId( ) );
        _portlet.setPluginName( QuicklinksPlugin.PLUGIN_NAME );
        _portlet.setPageId( _nPageId );
        _portlet.setStyleId( 0 );
        _portlet.setColumn( 1 );
        _portlet.setOrder( 1 );
        _portlet.setName( "QuicklinksPortletCacheTest" );
        _portlet.setStatus( Portlet.STATUS_PUBLISHED );
        _portlet.setDisplayPortletTitle( 0 );
        _portlet.setDeviceDisplayFlags( Portlet.FLAG_DISPLAY_ON_NORMAL_DEVICE | Portlet.FLAG_DISPLAY_ON_LARGE_DEVICE | Portlet.FLAG_DISPLAY_ON_XLARGE_DEVICE );
        QuicklinksPortletHome.getInstance( ).create( _portlet );

        _bCacheWasEnabled = _portletCache.isCacheEnable( );
        _portletCache.enableCache( true );
        _strKey = "[portlet:" + _portlet.getId( ) + "][test]";
    }

    @AfterEach
    protected void tearDown( ) throws Exception
    {
        _portletCache.removeKey( _strKey );
        _portletCache.enableCache( _bCacheWasEnabled );
        QuicklinksPortletHome.getInstance( ).remove( _portlet );
        QuicklinksHome.remove( _quicklinks.getId( ), _plugin );
        _pageService.removePage( _nPageId );
        super.tearDown( );
    }

    @Test
    public void testModifyingTheQuicklinksInvalidatesItsPortlets( )
    {
        cache( );
        _quicklinks.setCssStyle( "changed" );
        QuicklinksHome.update( _quicklinks, _plugin );

        assertNull( _portletCache.getFromCache( _strKey ), "the cached portlet should be removed after a change of the quicklinks" );
    }

    @Test
    public void testChangingAnEntryInvalidatesThePortlets( )
    {
        cache( );
        IEntry entry = createEntry( );
        assertNull( _portletCache.getFromCache( _strKey ), "the cached portlet should be removed after an entry is created" );

        cache( );
        entry.setTitle( "changed" );
        EntryHome.update( entry, _plugin );
        assertNull( _portletCache.getFromCache( _strKey ), "the cached portlet should be removed after an entry is modified" );

        cache( );
        EntryHome.remove( entry.getId( ), _plugin );
        assertNull( _portletCache.getFromCache( _strKey ), "the cached portlet should be removed after an entry is removed" );
    }

    private void cache( )
    {
        _portletCache.putInCache( _strKey, "cached" );
        assertNotNull( _portletCache.getFromCache( _strKey ) );
    }

    private IEntry createEntry( )
    {
        EntryInternalLink entry = new EntryInternalLink( );
        entry.setEntryType( EntryTypeHome.findByPrimaryKey( ENTRY_TYPE_INTERNAL_LINK, _plugin ) );
        entry.setIdQuicklinks( _quicklinks.getId( ) );
        entry.setIdParent( EntryHome.ROOT_PARENT_ID );
        entry.setIdOrder( 0 );
        entry.setTitle( "entry" );
        entry.setContent( "entry" );

        return EntryHome.create( entry, _plugin );
    }
}
