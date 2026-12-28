/*
 * Copyright (c) 2002-2020, City of Paris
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

import java.util.ArrayList;
import java.util.Collection;

import fr.paris.lutece.plugins.quicklinks.business.portlet.QuicklinksPortletHome;
import fr.paris.lutece.portal.service.plugin.Plugin;
import jakarta.enterprise.inject.spi.CDI;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import fr.paris.lutece.util.ReferenceList;

/**
 *
 * class EntryHome
 *
 */
public final class EntryHome
{
    private static final Logger LOGGER = LogManager.getLogger( );
    public static final int FIRST_ORDER = 0;
    public static final int ROOT_PARENT_ID = 0;
    protected static final int STEP = 1;

    // Static variable pointed at the DAO instance
    private static IEntryDAO _dao = CDI.current( ).select( IEntryDAO.class ).get( );

    /**
     * Private constructor - this class need not be instantiated
     */
    private EntryHome( )
    {
    }

    /**
     * Returns an instance of a {@link Entry} whose identifier is specified in
     * parameter
     *
     * @param nKey   The {@link Entry} primary key
     * @param plugin the {@link Plugin}
     * @return an instance of {@link Entry}
     */
    public static IEntry findByPrimaryKey( int nKey, Plugin plugin )
    {
        IEntry entry = _dao.load( nKey, plugin );

        if ( entry == null )
        {
            return null;
        }

        EntryType entryType = EntryTypeHome.findByPrimaryKey( entry.getEntryType( ).getId( ), plugin );
        entry.setEntryType( entryType );

        return setSpecificEntry( entry, plugin );
    }

    /**
     * Load the specific entry and return it
     * 
     * @param entryType The type of {@link Entry}
     * @param plugin    The {@link Plugin}
     * @return The new empty specific entry
     */
    public static IEntry getSpecificEntry( EntryType entryType, Plugin plugin )
    {
        IEntry entrySpecific = null;

        try
        {
            entrySpecific = (IEntry) Class.forName( entryType.getClassName( ) ).getDeclaredConstructor( ).newInstance( );
        }
        catch ( ReflectiveOperationException e )
        {
            LOGGER.error( "The class {} of a quicklinks entry type cannot be created", entryType.getClassName( ), e );
            return null;
        }

        entrySpecific.loadSpecificParameters( plugin );

        return entrySpecific;
    }

    /**
     * Insert a new record in the table.
     * 
     * @param entry  The Instance of the object {@link Entry}
     * @param plugin The {@link Plugin} using this data access service
     * @return new entry
     */
    public static IEntry create( IEntry entry, Plugin plugin )
    {
        // Move down all orders in new list
        for ( IEntry entryChangeOrder : findSiblings( entry.getIdQuicklinks( ), entry.getIdParent( ), plugin ) )
        {
            if ( entryChangeOrder.getIdOrder( ) >= entry.getIdOrder( ) )
            {
                entryChangeOrder.setIdOrder( entryChangeOrder.getIdOrder( ) + STEP );
                _dao.store( entryChangeOrder, plugin );
            }
        }

        _dao.insert( entry, plugin );

        entry.createSpecificParameters( plugin );
        QuicklinksPortletHome.invalidateByIdQuicklinks( entry.getIdQuicklinks( ) );

        return entry;
    }

    /**
     * Delete the {@link Entry} specified by identifier, and its sub-entries
     * 
     * @param nId    The identifier
     * @param plugin The {@link Plugin} using this data access service
     */
    public static void remove( int nId, Plugin plugin )
    {
        IEntry entryOld = findByPrimaryKey( nId, plugin );

        if ( entryOld == null )
        {
            return;
        }

        // The sub-entries go with their parent
        for ( IEntry child : findByParentId( nId, plugin ) )
        {
            remove( child.getId( ), plugin );
        }

        // Move up all orders in old list
        for ( IEntry entryChangeOrder : findSiblings( entryOld.getIdQuicklinks( ), entryOld.getIdParent( ), plugin ) )
        {
            if ( entryChangeOrder.getIdOrder( ) > entryOld.getIdOrder( ) )
            {
                entryChangeOrder.setIdOrder( entryChangeOrder.getIdOrder( ) - STEP );
                _dao.store( entryChangeOrder, plugin );
            }
        }

        _dao.delete( nId, plugin );

        entryOld.removeSpecificParameters( plugin );
        QuicklinksPortletHome.invalidateByIdQuicklinks( entryOld.getIdQuicklinks( ) );
    }

    /**
     * Count the sub-entries of an entry, at every level (removed with the entry)
     * 
     * @param nId    The identifier of the entry
     * @param plugin The {@link Plugin} using this data access service
     * @return the number of sub-entries
     */
    public static int countSubEntries( int nId, Plugin plugin )
    {
        int nCount = 0;

        for ( IEntry child : findByParentId( nId, plugin ) )
        {
            nCount += 1 + countSubEntries( child.getId( ), plugin );
        }

        return nCount;
    }

    /**
     * Update The {@link Entry}
     * 
     * @param entry  The {@link Entry} to update
     * @param plugin The {@link Plugin} using this data access service
     */
    public static void update( IEntry entry, Plugin plugin )
    {
        if ( entry == null )
        {
            return;
        }

        IEntry entryOld = findByPrimaryKey( entry.getId( ), plugin );

        if ( entryOld == null )
        {
            return;
        }

        // Move up all orders in old list
        Collection<IEntry> listEntryMoveUp = findSiblings( entryOld.getIdQuicklinks( ), entryOld.getIdParent( ), plugin );

        for ( IEntry entryChangeOrder : listEntryMoveUp )
        {
            if ( entryChangeOrder.getIdOrder( ) > entryOld.getIdOrder( ) )
            {
                entryChangeOrder.setIdOrder( entryChangeOrder.getIdOrder( ) - STEP );
                _dao.store( entryChangeOrder, plugin );
            }
        }

        // Move down all orders in new list
        Collection<IEntry> listEntryMoveDown = findSiblings( entry.getIdQuicklinks( ), entry.getIdParent( ), plugin );

        for ( IEntry entryChangeOrder : listEntryMoveDown )
        {
            if ( entryChangeOrder.getIdOrder( ) >= entry.getIdOrder( ) )
            {
                entryChangeOrder.setIdOrder( entryChangeOrder.getIdOrder( ) + STEP );
                _dao.store( entryChangeOrder, plugin );
            }
        }

        _dao.store( entry, plugin );

        entry.updateSpecificParameters( plugin );
        QuicklinksPortletHome.invalidateByIdQuicklinks( entry.getIdQuicklinks( ) );
    }

    /**
     * Find the entries that share the parent given: the root entries of the quicklinks for the root parent (all the entries
     * of the quicklinks would include the sub-entries, numbered per parent), the children of the parent otherwise
     *
     * @param nIdQuicklinks The {@link Quicklinks} identifier
     * @param nIdParent     The parent identifier
     * @param plugin        The {@link Plugin} using this data access service
     * @return The entries of the same level
     */
    private static Collection<IEntry> findSiblings( int nIdQuicklinks, int nIdParent, Plugin plugin )
    {
        if ( nIdParent == ROOT_PARENT_ID )
        {
            EntryFilter filter = new EntryFilter( );
            filter.setIdQuicklinks( nIdQuicklinks );
            filter.setIdParent( ROOT_PARENT_ID );

            return findByFilter( filter, plugin );
        }

        return findByParentId( nIdParent, plugin );
    }

    /**
     * Find All {@link Entry} for a quicklinks
     * 
     * @param nIdQuicklinks The {@link Quicklinks} identifier
     * @param plugin        The {@link Plugin} using this data access service
     * @return A {@link Collection} of {@link Entry}
     */
    public static Collection<IEntry> findByQuicklinksId( int nIdQuicklinks, Plugin plugin )
    {
        EntryFilter filter = new EntryFilter( );
        filter.setIdQuicklinks( nIdQuicklinks );

        return findByFilter( filter, plugin );
    }

    /**
     * Find All {@link Entry} who have the specified parent id
     * 
     * @param nIdParent The {@link Quicklinks} identifier
     * @param plugin    The {@link Plugin} using this data access service
     * @return A {@link Collection} of {@link Entry}
     */
    public static Collection<IEntry> findByParentId( int nIdParent, Plugin plugin )
    {
        EntryFilter filter = new EntryFilter( );
        filter.setIdParent( nIdParent );

        return findByFilter( filter, plugin );
    }

    /**
     * Find All {@link Entry} and put them in a {@link ReferenceList}
     * 
     * @param plugin The {@link Plugin} using this data access service
     * @return A ReferenceList
     */
    public static ReferenceList findReferenceList( Plugin plugin )
    {
        EntryFilter filter = new EntryFilter( );
        ReferenceList referenceList = new ReferenceList( );

        for ( IEntry entry : _dao.findByFilter( filter, plugin ) )
        {
            referenceList.addItem( entry.getId( ), entry.getTitle( ) );
        }

        return referenceList;
    }

    /**
     * Find all {@link Entry} corresponding to {@link EntryFilter}
     * 
     * @param entryFilter The {@link EntryFilter}
     * @param plugin      The {@link Plugin} using this data access service
     * @return A {@link Collection} of {@link Entry}
     */
    public static Collection<IEntry> findByFilter( EntryFilter entryFilter, Plugin plugin )
    {
        Collection<IEntry> listEntrySpecific = new ArrayList<>( );
        Collection<IEntry> listEntry = _dao.findByFilter( entryFilter, plugin );

        for ( IEntry entry : listEntry )
        {
            EntryType entryType = EntryTypeHome.findByPrimaryKey( entry.getEntryType( ).getId( ), plugin );
            entry.setEntryType( entryType );
            listEntrySpecific.add( setSpecificEntry( entry, plugin ) );
        }

        return listEntrySpecific;
    }

    /**
     * Load the specific entry and return it
     * 
     * @param entry  The generic {@link Entry}
     * @param plugin The {@link Plugin}
     * @return The specific entry
     */
    private static IEntry setSpecificEntry( IEntry entry, Plugin plugin )
    {
        IEntry entrySpecific = null;

        try
        {
            entrySpecific = (IEntry) Class.forName( entry.getEntryType( ).getClassName( ) ).getDeclaredConstructor( ).newInstance( );
        }
        catch ( ReflectiveOperationException e )
        {
            // class doesn't exist
            LOGGER.error( "The class {} of a quicklinks entry type cannot be created", entry.getEntryType( ).getClassName( ), e );

            return null;
        }

        entrySpecific.setId( entry.getId( ) );
        entrySpecific.setIdQuicklinks( entry.getIdQuicklinks( ) );
        entrySpecific.setIdOrder( entry.getIdOrder( ) );
        entrySpecific.setIdParent( entry.getIdParent( ) );
        entrySpecific.setEntryType( entry.getEntryType( ) );

        entrySpecific.loadSpecificParameters( plugin );

        return entrySpecific;
    }

    /**
     * Returns an instance of the {@link IEntry} whose identifier is specified in
     * parameter
     *
     * @param nIdQuicklinks The quicklinks identifier
     * @param nIdParent     The primary key of the parent {@link IEntry}
     * @param nOrder        The order id
     * @param plugin        The current plugin using this method
     * @return An instance of the {@link IEntry} which corresponds to the parent id
     *         and order id
     */
    public static IEntry findByOrder( int nIdQuicklinks, int nIdParent, int nOrder, Plugin plugin )
    {
        EntryFilter filter = new EntryFilter( );
        filter.setIdParent( nIdParent );
        filter.setIdOrder( nOrder );
        filter.setIdQuicklinks( nIdQuicklinks );

        Collection<IEntry> listEntry = findByFilter( filter, plugin );

        if ( listEntry.size( ) != 1 )
        {
            return null;
        }

        return listEntry.iterator( ).next( );
    }

    /**
     * Get the max order of a parent {@link IEntry}
     * 
     * @param nIdParent     The id of the parent {@link IEntry}
     * @param nIdQuicklinks The id of the {@link Quicklinks}
     * @param plugin        The {@link Plugin}
     * @return the max order
     */
    private static int countEntry( int nIdQuicklinks, int nIdParent, Plugin plugin )
    {
        EntryFilter filter = new EntryFilter( );
        filter.setIdParent( nIdParent );
        filter.setIdQuicklinks( nIdQuicklinks );

        Collection<IEntry> listEntry = findByFilter( filter, plugin );

        return listEntry.size( );
    }

    /**
     * Move down an {@link IEntry} into the list
     * 
     * @param nId           The id of the {@link IEntry}
     * @param plugin        The plugin
     */
    public static void goDown( int nId, Plugin plugin )
    {
        IEntry entryDown = findByPrimaryKey( nId, plugin );

        if ( entryDown == null )
        {
            return;
        }

        int nCountEntry = countEntry( entryDown.getIdQuicklinks( ), entryDown.getIdParent( ), plugin );

        if ( entryDown.getIdOrder( ) >= nCountEntry )
        {
            return;
        }

        entryDown.setIdOrder( entryDown.getIdOrder( ) + STEP );

        // Commit
        update( entryDown, plugin );
    }

    /**
     * Move up an {@link IEntry} into the list
     * 
     * @param nId           The id of the {@link IEntry}
     * @param plugin        The plugin
     */
    public static void goUp( int nId, Plugin plugin )
    {
        IEntry entryUp = findByPrimaryKey( nId, plugin );

        if ( ( entryUp == null ) || ( entryUp.getIdOrder( ) <= FIRST_ORDER ) )
        {
            return;
        }

        entryUp.setIdOrder( entryUp.getIdOrder( ) - STEP );

        // Commit
        update( entryUp, plugin );
    }

    /**
     * Set the {@link IEntry} into another parent {@link IEntry}
     * 
     * @param nId    The {@link IEntry} to move
     * @param plugin The plugin
     */
    public static void goIn( int nId, Plugin plugin )
    {
        IEntry entryIn = findByPrimaryKey( nId, plugin );

        if ( entryIn == null )
        {
            return;
        }

        IEntry entryParent = findByOrder( entryIn.getIdQuicklinks( ), entryIn.getIdParent( ),
                entryIn.getIdOrder( ) + STEP, plugin );

        if ( entryParent == null )
        {
            return;
        }

        entryIn.setIdOrder( FIRST_ORDER );
        entryIn.setIdParent( entryParent.getId( ) );
        update( entryIn, plugin );
    }

    /**
     * Set the {@link IEntry} out of another parent {@link IEntry}
     * 
     * @param nId    The {@link IEntry} to move
     * @param plugin The plugin
     */
    public static void goOut( int nId, Plugin plugin )
    {
        IEntry entryOut = findByPrimaryKey( nId, plugin );

        if ( entryOut == null )
        {
            return;
        }

        IEntry entryParent = findByPrimaryKey( entryOut.getIdParent( ), plugin );

        if ( ( entryParent == null ) )
        {
            return;
        }

        entryOut.setIdOrder( entryParent.getIdOrder( ) );
        entryOut.setIdParent( entryParent.getIdParent( ) );
        update( entryOut, plugin );
    }
}
